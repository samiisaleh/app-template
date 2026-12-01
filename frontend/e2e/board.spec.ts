import { expect, test, type Page } from '@playwright/test'

const unique = (prefix: string) => `${prefix}_${Date.now().toString(36)}${Math.floor(Math.random() * 1e4)}`

async function signUp(page: Page, username: string) {
  await page.goto('/')
  await page.getByRole('button', { name: 'Need an account? Sign up' }).click()
  await page.getByPlaceholder('Username').fill(username)
  await page.getByPlaceholder('Password').fill('password123')
  await page.getByRole('button', { name: 'Sign up' }).click()
  await expect(page.getByText(`@${username}`)).toBeVisible()
}

test('a visitor can read the board but must log in to post', async ({ page }) => {
  await page.goto('/')
  await expect(page.getByRole('heading', { name: 'Message Board' })).toBeVisible()
  await expect(page.getByRole('button', { name: 'Log in' })).toBeVisible()
  await expect(page.getByPlaceholder("What's on your mind?")).toHaveCount(0)
})

test('a member can post, like, unlike and delete their post', async ({ page }) => {
  const me = unique('e2e')
  await signUp(page, me)

  const text = `Hello from ${me}`
  await page.getByPlaceholder("What's on your mind?").fill(text)
  await page.getByRole('button', { name: 'Post' }).click()

  const post = page.getByRole('article').filter({ hasText: text })
  await expect(post).toBeVisible()

  await post.getByRole('button', { name: /♡ 0/ }).click()
  await expect(post.getByRole('button', { name: /♥ 1/ })).toHaveAttribute('aria-pressed', 'true')
  await post.getByRole('button', { name: /♥ 1/ }).click()
  await expect(post.getByRole('button', { name: /♡ 0/ })).toBeVisible()

  await post.getByRole('button', { name: 'Delete' }).click()
  await expect(post).toHaveCount(0)
})

test('another user sees the post, can like it, but cannot delete it', async ({ browser }) => {
  const author = await browser.newPage()
  const name = unique('author')
  await signUp(author, name)
  const text = `Shared by ${name}`
  await author.getByPlaceholder("What's on your mind?").fill(text)
  await author.getByRole('button', { name: 'Post' }).click()
  await expect(author.getByRole('article').filter({ hasText: text })).toBeVisible()

  const reader = await browser.newPage()
  await signUp(reader, unique('reader'))
  const post = reader.getByRole('article').filter({ hasText: text })
  await expect(post).toBeVisible()
  await expect(post.getByRole('button', { name: 'Delete' })).toHaveCount(0)
  await post.getByRole('button', { name: /♡ 0/ }).click()
  await expect(post.getByRole('button', { name: /♥ 1/ })).toBeVisible()

  // The like persisted: the author sees it after reloading.
  await author.reload()
  await expect(author.getByRole('article').filter({ hasText: text }).getByRole('button', { name: /♡ 1/ })).toBeVisible()
})

test('a session survives a reload, and logging out ends it', async ({ page }) => {
  const me = unique('keep')
  await signUp(page, me)
  await page.reload()
  await expect(page.getByText(`@${me}`)).toBeVisible()
  await page.getByRole('button', { name: 'Log out' }).click()
  await expect(page.getByRole('button', { name: 'Log in' })).toBeVisible()
})
