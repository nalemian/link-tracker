package backend.academy.linktracker.scrapper;

import io.lettuce.core.internal.HostAndPort;
import io.lettuce.core.resource.MappingSocketAddressResolver;
import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.data.redis.autoconfigure.ClientResourcesBuilderCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

@TestConfiguration(proxyBeanMethods = false)
public class ValkeyClusterTestConfiguration {

    @Bean
    ClientResourcesBuilderCustomizer valkeyClusterAddressMapper() {
        return builder -> builder.socketAddressResolver(MappingSocketAddressResolver.create(this::mapValkeyAddress));
    }

    private HostAndPort mapValkeyAddress(HostAndPort address) {
        Integer mappedPort = valkeyAddressMap().get(address.getHostText());
        if (mappedPort == null) {
            return address;
        }
        return HostAndPort.of("localhost", mappedPort);
    }

    private Map<String, Integer> valkeyAddressMap() {
        Map<String, Integer> addresses = new HashMap<>();
        IntegrationTestContainers.valkeyNodes().forEach((alias, container) -> {
            addresses.put(alias, container.getMappedPort(6379));
            container
                    .getContainerInfo()
                    .getNetworkSettings()
                    .getNetworks()
                    .values()
                    .forEach(network -> addresses.put(network.getIpAddress(), container.getMappedPort(6379)));
        });
        return addresses;
    }
}
