const app = require('./app');
const { createEurekaClient, register } = require('./config/eureka');

const PORT = Number(process.env.PORT || 8083);

const server = app.listen(PORT, (err) => {
  if (err) {
    console.error(`Cannot start on port ${PORT}: ${err.message}`);
    process.exit(1);
  }
  console.log(`meeting microservice running on http://localhost:${PORT}`);
  console.log(`Swagger UI: http://localhost:${PORT}/swagger-ui`);

  const eureka = createEurekaClient(PORT);
  register(eureka);

  // Ctrl+C: leave the registry before stopping
  const stop = () => {
    eureka.stop(() => server.close(() => process.exit(0)));
    setTimeout(() => process.exit(0), 3000).unref();
  };
  process.on('SIGINT', stop);
  process.on('SIGTERM', stop);
});
