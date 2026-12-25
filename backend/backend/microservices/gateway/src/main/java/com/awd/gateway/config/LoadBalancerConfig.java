package com.awd.gateway.config;

import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Part 3, question 3: Random for Candidat only. The other services keep the default algorithm.
 * Add the profile "round-robin" to put Candidat back on the default one (question 2.b).
 */
@Configuration
@Profile("!round-robin")
@LoadBalancerClient(name = "candidat", configuration = CandidatLoadBalancerConfig.class)
public class LoadBalancerConfig {
}
