#!/usr/bin/env python3
"""Create the Railway deployment for an app repo:
  - project with PR preview environments
  - Postgres 18 (sleeps when idle)
  - `web`: the Spring Boot API from the root Dockerfile (sleeps when idle, ~17 s to wake)
  - `front`: Caddy serving the website, always on, proxying /api to `web` (shows the coffee screen while it wakes)
  - variables, health checks, and a public URL on `front`
All settings go through Railway's API: Railway deprecated railway.json config files.

Usage:   python3 scripts/railway_setup.py <owner/repo> [project-name]
Needs:   a Railway API token. In cloud sessions the network proxy injects it for backboard.railway.com.
         Railway's GitHub app must have access to the repo.
Prints:  ids and the public URL. Never prints secrets.
"""
import json
import secrets
import sys
import time
import urllib.error
import urllib.request

API = "https://backboard.railway.com/graphql/v2"
DONE = ("SUCCESS", "FAILED", "CRASHED", "REMOVED")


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


def create_service(project_id, repo, name):
    sid = gql("mutation($i: ServiceCreateInput!) { serviceCreate(input: $i) { id } }",
              {"i": {"projectId": project_id, "name": name, "source": {"repo": repo}, "branch": "main"}}
              )["serviceCreate"]["id"]
    # serviceCreate's branch doesn't always stick: connect explicitly.
    gql("mutation($id: String!, $i: ServiceConnectInput!) { serviceConnect(id: $id, input: $i) { id } }",
        {"id": sid, "i": {"repo": repo, "branch": "main"}})
    return sid


def configure(service_id, env_id, settings):
    gql("mutation($s: String!, $e: String!, $i: ServiceInstanceUpdateInput!) "
        "{ serviceInstanceUpdate(serviceId: $s, environmentId: $e, input: $i) }",
        {"s": service_id, "e": env_id, "i": settings})


def set_vars(project_id, env_id, service_id, variables):
    gql("mutation($i: VariableCollectionUpsertInput!) { variableCollectionUpsert(input: $i) }",
        {"i": {"projectId": project_id, "environmentId": env_id, "serviceId": service_id, "variables": variables}})


def deploy(service_id, env_id):
    return gql("mutation($s: String!, $e: String!) { serviceInstanceDeployV2(serviceId: $s, environmentId: $e) }",
               {"s": service_id, "e": env_id})["serviceInstanceDeployV2"]


def wait(deployment_ids):
    status = {}
    for _ in range(90):
        for name, dep in deployment_ids.items():
            status[name] = gql("query($id: String!) { deployment(id: $id) { status } }", {"id": dep})["deployment"]["status"]
        if all(s in DONE for s in status.values()):
            break
        time.sleep(10)
    return status


def main():
    if len(sys.argv) < 2 or "/" not in sys.argv[1]:
        sys.exit(__doc__)
    repo = sys.argv[1]
    name = sys.argv[2] if len(sys.argv) > 2 else repo.split("/", 1)[1]

    project = gql("""mutation($i: ProjectCreateInput!) { projectCreate(input: $i) {
                       id environments { edges { node { id } } } } }""",
                  {"i": {"name": name, "prDeploys": True}})["projectCreate"]
    project_id = project["id"]
    env_id = project["environments"]["edges"][0]["node"]["id"]
    print(f"project {name}: {project_id}")

    template = gql('{ template(code: "postgres") { id serializedConfig } }')["template"]
    gql("mutation($i: TemplateDeployV2Input!) { templateDeployV2(input: $i) { workflowId } }",
        {"i": {"projectId": project_id, "environmentId": env_id,
               "templateId": template["id"], "serializedConfig": template["serializedConfig"]}})
    print("postgres: deploying")

    web = create_service(project_id, repo, "web")
    configure(web, env_id, {"healthcheckPath": "/actuator/health", "healthcheckTimeout": 180,
                            "restartPolicyType": "ON_FAILURE", "sleepApplication": True})
    set_vars(project_id, env_id, web, {
        "APP_ENV": "prod",
        "JWT_SECRET": secrets.token_urlsafe(48),
        "DB_URL": "jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}",
        "DB_USER": "${{Postgres.PGUSER}}",
        "DB_PASSWORD": "${{Postgres.PGPASSWORD}}",
        "MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE": "health",
    })
    print(f"web (API, sleeps when idle): {web}  (JWT_SECRET generated, not shown)")

    front = create_service(project_id, repo, "front")
    configure(front, env_id, {"rootDirectory": "/frontend", "healthcheckPath": "/", "healthcheckTimeout": 60,
                              "restartPolicyType": "ON_FAILURE", "sleepApplication": False})
    set_vars(project_id, env_id, front, {"API_UPSTREAM": "${{web.RAILWAY_PRIVATE_DOMAIN}}:8080"})
    domain = gql("mutation($i: ServiceDomainCreateInput!) { serviceDomainCreate(input: $i) { domain } }",
                 {"i": {"environmentId": env_id, "serviceId": front, "targetPort": 8080}}
                 )["serviceDomainCreate"]["domain"]
    print(f"front (website, always on): {front}")

    # Postgres is created asynchronously by the template. Sleep applies from its next deploy (verified), so redeploy.
    postgres = None
    for _ in range(24):
        services = gql("query($id: String!) { project(id: $id) { services { edges { node { id name } } } } }",
                       {"id": project_id})["project"]["services"]["edges"]
        postgres = next((s["node"]["id"] for s in services if s["node"]["name"] == "Postgres"), None)
        if postgres:
            break
        time.sleep(5)
    if postgres:
        configure(postgres, env_id, {"sleepApplication": True})
        gql("mutation($s: String!, $e: String!) { serviceInstanceRedeploy(serviceId: $s, environmentId: $e) }",
            {"s": postgres, "e": env_id})
        print("postgres: sleeps when idle")
    else:
        print("WARNING: Postgres service not found yet; enable sleep on it in the Railway dashboard")

    print("deploying web + front… (first build ~5 min)")
    status = wait({"web": deploy(web, env_id), "front": deploy(front, env_id)})
    print(f"deployments: {status}")
    print(f"URL: https://{domain}")
    if any(s != "SUCCESS" for s in status.values()):
        sys.exit("A deployment didn't succeed: check its build logs in Railway.")


if __name__ == "__main__":
    main()
