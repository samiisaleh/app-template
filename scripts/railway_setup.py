#!/usr/bin/env python3
"""Create the Railway deployment for an app repo: project (with PR preview environments), Postgres 18,
the `web` service built from the repo's root Dockerfile on `main`, its variables, and a public domain.

Usage:   python3 scripts/railway_setup.py <owner/repo> [project-name]
Needs:   a Railway API token. In cloud sessions the network proxy injects it for backboard.railway.com,
         so nothing is passed here. Railway's GitHub app must have access to the repo.
Prints:  the project id and the public URL. Never prints secrets.
"""
import json
import secrets
import sys
import time
import urllib.error
import urllib.request

API = "https://backboard.railway.com/graphql/v2"


def gql(query, variables=None):
    body = json.dumps({"query": query, "variables": variables or {}}).encode()
    # A plain client name: Railway's CDN rejects Python's default user agent.
    req = urllib.request.Request(API, body, {"Content-Type": "application/json", "User-Agent": "curl/8.5.0"})
    try:
        data = json.load(urllib.request.urlopen(req, timeout=60))
    except urllib.error.HTTPError as e:
        sys.exit(f"Railway API HTTP {e.code}: {e.read().decode()[:300]}")
    if data.get("errors"):
        sys.exit(f"Railway API error: {data['errors'][0]['message']}")
    return data["data"]


def main():
    if len(sys.argv) < 2 or "/" not in sys.argv[1]:
        sys.exit(__doc__)
    repo = sys.argv[1]
    name = sys.argv[2] if len(sys.argv) > 2 else repo.split("/", 1)[1]

    project = gql("""mutation($i: ProjectCreateInput!) { projectCreate(input: $i) {
                       id environments { edges { node { id name } } } } }""",
                  {"i": {"name": name, "prDeploys": True}})["projectCreate"]
    project_id = project["id"]
    env_id = project["environments"]["edges"][0]["node"]["id"]
    print(f"project {name}: {project_id}")

    template = gql('{ template(code: "postgres") { id serializedConfig } }')["template"]
    gql("mutation($i: TemplateDeployV2Input!) { templateDeployV2(input: $i) { workflowId } }",
        {"i": {"projectId": project_id, "environmentId": env_id,
               "templateId": template["id"], "serializedConfig": template["serializedConfig"]}})
    print("postgres: deploying")

    service_id = gql("mutation($i: ServiceCreateInput!) { serviceCreate(input: $i) { id } }",
                     {"i": {"projectId": project_id, "name": "web", "source": {"repo": repo}, "branch": "main"}}
                     )["serviceCreate"]["id"]
    # serviceCreate's branch doesn't always stick: connect explicitly.
    gql('mutation($id: String!, $i: ServiceConnectInput!) { serviceConnect(id: $id, input: $i) { id } }',
        {"id": service_id, "i": {"repo": repo, "branch": "main"}})
    print(f"web service: {service_id}")

    gql("mutation($i: VariableCollectionUpsertInput!) { variableCollectionUpsert(input: $i) }",
        {"i": {"projectId": project_id, "environmentId": env_id, "serviceId": service_id, "variables": {
            "APP_ENV": "prod",
            "JWT_SECRET": secrets.token_urlsafe(48),
            "DB_URL": "jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}",
            "DB_USER": "${{Postgres.PGUSER}}",
            "DB_PASSWORD": "${{Postgres.PGPASSWORD}}",
            "MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE": "health",
        }}})
    print("variables: set (JWT_SECRET generated, not shown)")

    # Sleep when idle (Railway Serverless): web via railway.json; Postgres here.
    postgres_id = None
    for _ in range(24):  # the template creates Postgres asynchronously
        services = gql('query($id: String!) { project(id: $id) { services { edges { node { id name } } } } }',
                       {"id": project_id})["project"]["services"]["edges"]
        postgres_id = next((s["node"]["id"] for s in services if s["node"]["name"] == "Postgres"), None)
        if postgres_id:
            break
        time.sleep(5)
    if postgres_id:
        gql('mutation($s: String!, $e: String!) { serviceInstanceUpdate(serviceId: $s, environmentId: $e, input: { sleepApplication: true }) }',
            {"s": postgres_id, "e": env_id})
        # The setting only applies from the next deploy (verified): restart Postgres. Data is on a volume.
        gql('mutation($s: String!, $e: String!) { serviceInstanceRedeploy(serviceId: $s, environmentId: $e) }',
            {"s": postgres_id, "e": env_id})
        print("postgres: sleeps when idle")
    else:
        print("WARNING: Postgres service not found yet; enable 'sleep' on it in the Railway dashboard")

    domain = gql("mutation($i: ServiceDomainCreateInput!) { serviceDomainCreate(input: $i) { domain } }",
                 {"i": {"environmentId": env_id, "serviceId": service_id, "targetPort": 8080}}
                 )["serviceDomainCreate"]["domain"]

    deployment_id = gql('mutation($s: String!, $e: String!) { serviceInstanceDeployV2(serviceId: $s, environmentId: $e) }',
                        {"s": service_id, "e": env_id})["serviceInstanceDeployV2"]
    print("deploying… (first build takes ~5 min)")
    status = "?"
    for _ in range(90):
        status = gql('query($id: String!) { deployment(id: $id) { status } }', {"id": deployment_id})["deployment"]["status"]
        if status in ("SUCCESS", "FAILED", "CRASHED", "REMOVED"):
            break
        time.sleep(10)
    print(f"deployment: {status}")
    print(f"URL: https://{domain}")
    if status != "SUCCESS":
        sys.exit(f"Check the build logs: deployment {deployment_id}")


if __name__ == "__main__":
    main()
