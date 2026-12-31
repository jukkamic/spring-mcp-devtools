package dev.scaffoldkit.mcp.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.FileNotFoundException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

class SpringConfigurationToolTest {
    private final ApplicationContext context = mock(ApplicationContext.class);
    private final ResourceLoader loader = mock(ResourceLoader.class);
    private final SpringConfigurationTool tool = new SpringConfigurationTool(context, loader);

    @Test
    void listsShortAndProjectBeanNamesInSortedOrder() {
        when(context.getBeanDefinitionNames()).thenReturn(new String[] {
                "orderService", "org.springframework.context.annotation.internalConfigurationAnnotationProcessor",
                "dev.scaffoldkit.AppConfig", "accountController"
        });

        assertEquals(List.of("accountController", "dev.scaffoldkit.AppConfig", "orderService"),
                tool.listProjectBeans());
    }

    @Test
    void reportsParentVersionPropertiesAndDependenciesWithOptionalFields() {
        String pom = """
                <project xmlns="http://maven.apache.org/POM/4.0.0">
                  <parent>
                    <groupId>example</groupId><artifactId>parent</artifactId><version>2</version>
                  </parent>
                  <properties>
                    <client.version> 1.2 </client.version>
                    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
                  </properties>
                  <dependencies>
                    <dependency>
                      <groupId>example</groupId><artifactId>client</artifactId>
                      <version>${client.version}</version><scope>test</scope>
                    </dependency>
                    <dependency><groupId>example</groupId><artifactId>api</artifactId></dependency>
                  </dependencies>
                </project>
                """;
        when(loader.getResource("file:./pom.xml")).thenReturn(new ByteArrayResource(pom.getBytes(StandardCharsets.UTF_8)));

        String report = tool.listPomDependencies();

        assertTrue(report.contains("Group ID: example\nArtifact ID: parent\nVersion: 2"));
        assertTrue(report.contains("- client.version: 1.2"));
        assertFalse(report.contains("sourceEncoding"));
        assertTrue(report.contains("- example:client:${client.version} (scope: test)\n"));
        assertTrue(report.contains("- example:api\n"));
        assertFalse(report.contains("Dependency Management:"));
    }

    @Test
    void missingPomReturnsTheReadError() throws Exception {
        Resource missing = mock(Resource.class);
        when(loader.getResource("file:./pom.xml")).thenReturn(missing);
        when(missing.getInputStream()).thenThrow(new FileNotFoundException("missing POM"));

        assertEquals("Error reading pom.xml: missing POM", tool.listPomDependencies());
    }
}
