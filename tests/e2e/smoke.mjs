import { chromium } from 'playwright-core'
import { strict as assert } from 'node:assert'

const [consolePort, publicPort] = process.argv.slice(2)
const admin = 'http://127.0.0.1:' + consolePort
const blog = 'http://127.0.0.1:' + publicPort
const browser = await chromium.launch({ channel: 'msedge', headless: true })
try {
    const context = await browser.newContext({ serviceWorkers: 'block' })
    await context.route('**/*', route => {
        const url = new URL(route.request().url())
        return url.hostname === '127.0.0.1' &&
            [consolePort, publicPort, process.env.XB_STORAGE_PORT].includes(url.port)
            ? route.continue() : route.abort()
    })
    const page = await context.newPage()
    page.setDefaultTimeout(15000)
    await page.goto(blog, { waitUntil: 'domcontentloaded' })
    const first = page.locator('.article-title').first()
    await first.waitFor()
    assert.match(await first.innerText(), /XBlog 开发笔记/)
    await first.click()
    await page.waitForURL(/\/Article\/\d+/)
    await page.getByText('本地示例', { exact: false }).first().waitFor()

    await page.goto(admin + '/login', { waitUntil: 'domcontentloaded' })
    await page.getByPlaceholder('请输入管理员账号').fill('manager')
    await page.getByPlaceholder('请输入管理员密码').fill(process.env.XB_USER_PASSWORD)
    await page.locator('.submit-btn').click()
    await page.waitForURL(admin + '/dashboard')
    await page.locator('.dashboard-container').waitFor()
    await page.reload({ waitUntil: 'domcontentloaded' })
    await page.locator('.dashboard-container').waitFor()
    assert.equal(await page.getByText('系统管理', { exact: true }).count(), 0)
    await page.locator('.dashboard-container').getByText('站点设置', { exact: true }).first().click()
    await page.getByText('站点名称', { exact: false }).first().waitFor()
    assert.equal(await page.getByText('一键更新所有图片链接', { exact: true }).count(), 0)
    console.log('通过  Edge 首页、文章详情、管理员登录、刷新及站点权限')
} finally {
    await browser.close()
}
