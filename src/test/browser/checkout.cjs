const assert = require('node:assert/strict');
const { spawn } = require('node:child_process');
const { once } = require('node:events');
const net = require('node:net');
const path = require('node:path');
const { setTimeout: delay } = require('node:timers/promises');
const { chromium } = require('playwright');

async function checkout() {
    const socket = net.createServer();
    socket.listen(0, '127.0.0.1');
    await once(socket, 'listening');
    const port = socket.address().port;
    await new Promise(resolve => socket.close(resolve));
    const jar = path.resolve(process.argv[2] || 'build/libs/retail-gst-billing.jar');
    const java = process.env.JAVA_HOME ? path.join(process.env.JAVA_HOME, 'bin', 'java') : 'java';
    const app = spawn(java, ['-jar', jar, '--server.address=127.0.0.1', '--server.port=' + port,
        '--spring.profiles.active=h2', '--spring.datasource.url=jdbc:h2:mem:checkout;MODE=PostgreSQL',
        '--app.seed.enabled=true', '--app.seed.staff-password=BrowserTestStaff'], { windowsHide: true });
    let logs = '';
    app.stdout.on('data', data => logs += data);
    app.stderr.on('data', data => logs += data);
    let browser;
    try {
        browser = await chromium.launch({executablePath: process.env.CHROMIUM_PATH});
        const page = await browser.newPage();
        const root = 'http://127.0.0.1:' + port;
        for (let attempt = 0; attempt < 90; attempt++) {
            if (app.exitCode !== null) throw Error(logs.slice(-3000));
            try {
                if ((await fetch(root + '/login')).ok) break;
            } catch {}
            await delay(500);
        }
        for (let attempt = 0; attempt < 10; attempt++) {
            await page.goto(root + '/login');
            await page.getByLabel('Username').fill('staff');
            await page.getByLabel('Password').fill('BrowserTestStaff');
            await page.getByRole('button', {name:'Sign in'}).click();
            if (await page.getByRole('heading', {name:'Store overview'}).count()) break;
            await delay(500);
        }
        await page.getByRole('link', {name:'New invoice'}).click();
        await page.locator('#customer').selectOption({label:'Meera Sinha'});
        await page.locator('[name=productId]').selectOption({label:'A5 ruled notebook · NB-A5'});
        await page.getByLabel('Quantity').fill('2');
        await page.getByRole('button', {name:'Add line'}).click();
        await page.locator('[name=productId]').nth(1).selectOption({label:'Assam tea 250 g · TEA-250'});
        assert.equal(await page.locator('#subtotal').textContent(), '₹191.50');
        assert.equal(await page.locator('#cgst').textContent(), '₹8.15');
        assert.equal(await page.locator('#sgst').textContent(), '₹8.15');
        const total = await page.locator('#total').textContent();
        await page.getByRole('button', {name:'Finalize invoice'}).click();
        await page.getByRole('heading', {name:'Tax invoice'}).waitFor();
        assert.equal(await page.locator('article tbody tr').count(), 2);
        assert.equal(await page.locator('.bill-totals dd').last().textContent(), total);
        await page.emulateMedia({media:'print'});
        assert.equal(await page.locator('header').isVisible(), false);
        assert.equal(await page.getByRole('heading', {name:'Tax invoice'}).isVisible(), true);
        console.log('Two-item checkout, tax preview and print view passed.');
    } finally {
        if (browser) await browser.close();
        app.kill();
    }
}

checkout().catch(error => { console.error(error); process.exitCode = 1; });
