/**
 * Eureka registration of the meeting microservice.
 *
 * Environment variables (all optional):
 *   PORT           port of this instance          (8083)
 *   INSTANCE_HOST  host published in Eureka        (localhost)
 *   EUREKA_HOST / EUREKA_PORT                      (localhost / 8761)
 */
const { Eureka } = require('eureka-js-client');

const RETRY_MS = 10000;

function createEurekaClient(port) {
  const host = process.env.INSTANCE_HOST || 'localhost';
  const baseUrl = `http://${host}:${port}`;

  return new Eureka({
    instance: {
      app: 'MEETING',
      instanceId: `${host}:meeting:${port}`, // one id per port, so several instances can coexist
      hostName: host,
      ipAddr: '127.0.0.1',
      port: { $: port, '@enabled': true },
      vipAddress: 'meeting',
      homePageUrl: baseUrl,
      statusPageUrl: `${baseUrl}/info`,
      healthCheckUrl: `${baseUrl}/health`,
      dataCenterInfo: {
        '@class': 'com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo',
        name: 'MyOwn',
      },
    },
    eureka: {
      host: process.env.EUREKA_HOST || 'localhost',
      port: Number(process.env.EUREKA_PORT || 8761),
      servicePath: '/eureka/apps/',
      maxRetries: 1,
      requestRetryDelay: 500,
    },
  });
}

/** Registers the service. If Eureka is not running yet, tries again every 10 seconds. */
function register(client) {
  client.start((err) => {
    if (err) {
      console.warn(`Eureka is not reachable, new attempt in ${RETRY_MS / 1000} s`);
      setTimeout(() => register(client), RETRY_MS).unref();
    }
  });
}

module.exports = { createEurekaClient, register };
