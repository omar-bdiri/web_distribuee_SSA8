const { test, before, after } = require('node:test');
const assert = require('node:assert/strict');
const app = require('../src/app');
const { createEurekaClient } = require('../src/config/eureka');
const { name, version } = require('../package.json');

let server;
let baseUrl;

before(async () => {
  server = app.listen(0);
  await new Promise((resolve) => server.once('listening', resolve));
  baseUrl = `http://localhost:${server.address().port}`;
});

after(() => server.close());

test('GET /health returns UP', async () => {
  const res = await fetch(`${baseUrl}/health`);
  assert.equal(res.status, 200);
  assert.deepEqual(await res.json(), { status: 'UP' });
});

test('GET /info returns the name and version of package.json', async () => {
  const res = await fetch(`${baseUrl}/info`);
  assert.equal(res.status, 200);
  assert.deepEqual(await res.json(), { name, version });
});

test('the Eureka instance declares its port, health and info URLs', () => {
  const { instance } = createEurekaClient(8093).config;
  assert.equal(instance.app, 'MEETING');
  assert.equal(instance.port.$, 8093);
  assert.equal(instance.healthCheckUrl, 'http://localhost:8093/health');
  assert.equal(instance.statusPageUrl, 'http://localhost:8093/info');
});
