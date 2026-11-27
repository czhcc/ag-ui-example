package com.ac.richui.core;

import com.ac.mcp.contract.result.McpResult;
import com.ac.richui.core.context.RunScope;
import com.ac.richui.core.observation.DefaultObservationBuilder;
import com.ac.richui.core.presentation.PresentationValidator;
import com.ac.richui.core.result.InMemoryResultStore;
import java.net.URL;
import java.net.URLClassLoader;
import java.time.Duration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class PortableCoreBoundaryTest {
    @Test
    void portablePackagesLoadWithOnlyTheCoreAndContractArtifacts() throws Exception {
        URL[] artifacts = {
                RunScope.class.getProtectionDomain().getCodeSource().getLocation(),
                McpResult.class.getProtectionDomain().getCodeSource().getLocation()
        };
        try (var isolated = new URLClassLoader(artifacts, ClassLoader.getPlatformClassLoader())) {
            isolated.loadClass(RunScope.class.getName())
                    .getConstructor(String.class, String.class, String.class, String.class, String.class)
                    .newInstance("tenant", "user", "thread", "run", null);
            isolated.loadClass(DefaultObservationBuilder.class.getName()).getConstructor().newInstance();
            isolated.loadClass(PresentationValidator.class.getName()).getConstructor().newInstance();
            isolated.loadClass(InMemoryResultStore.class.getName()).getConstructor(Duration.class, int.class)
                    .newInstance(Duration.ofMinutes(1), 10);

            assertThrows(ClassNotFoundException.class, () -> isolated.loadClass("io.agentscope.core.ReActAgent"));
            assertThrows(ClassNotFoundException.class, () -> isolated.loadClass("org.springframework.web.bind.annotation.RestController"));
        }
        assertThrows(ClassNotFoundException.class, () -> Class.forName("com.alibaba.cloud.ai.graph.StateGraph"));
    }
}
