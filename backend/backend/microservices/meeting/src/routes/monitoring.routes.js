const { Router } = require('express');
const { name, version } = require('../../package.json');

const router = Router();

// GET /health - healthCheckUrl declared in Eureka
router.get('/health', (req, res) => res.status(200).json({ status: 'UP' }));

// GET /info - statusPageUrl declared in Eureka
router.get('/info', (req, res) => res.status(200).json({ name, version }));

module.exports = router;
