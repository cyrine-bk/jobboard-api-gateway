package tn.esprit.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Bean;
import tn.esprit.gateway.config.RandomLoadBalancerConfig;

@SpringBootApplication
@EnableDiscoveryClient
// Partie 3.3 : algorithme Random appliqué UNIQUEMENT au service candidat
// (les autres services gardent l'algorithme par défaut : Round Robin)
@LoadBalancerClient(name = "candidat", configuration = RandomLoadBalancerConfig.class)
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }

    /*
     * Partie 3 - Méthode 1 : configuration DYNAMIQUE par une classe de configuration.
     * "lb://<nom>" : la Gateway demande à Eureka les instances du service
     * et choisit l'une d'elles (load balancing).
     * Le chemin est transmis tel quel au microservice, il doit donc correspondre
     * aux chemins réels des contrôleurs.
     */
    @Bean
    public RouteLocator gatewayRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("candidat", r -> r.path("/mic1/**")
                        .uri("lb://candidat"))
                .route("job", r -> r.path("/api/jobs/**", "/api/categories/**")
                        .uri("lb://job"))
                .route("candidature", r -> r.path("/mic3/**")
                        .uri("lb://candidature"))
                .route("meeting", r -> r.path("/api/meetings/**")
                        .uri("lb://meeting"))
                .route("notification", r -> r.path("/api/notifications/**")
                        .uri("lb://notification"))
                .build();
    }

    /*
     * Partie 2 - Méthode 1 : configuration STATIQUE en Java (équivalent, pour information).
     * Les routes statiques actives sont déclarées dans application.properties (Méthode 2)
     * sur les chemins /static/<service>/**.
     *
     *     .route("candidat-static", r -> r.path("/static/candidat/**")
     *             .filters(f -> f.stripPrefix(2))
     *             .uri("http://localhost:8081"))
     */
}
