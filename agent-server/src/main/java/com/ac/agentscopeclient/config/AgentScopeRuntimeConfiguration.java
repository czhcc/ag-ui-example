package com.ac.agentscopeclient.config;

import com.ac.agentscopeclient.mcp.AgentScopeMcpRegistry;
import com.ac.runtime.agentscope.AgentScopeRichMiddleware;
import com.ac.runtime.agentscope.AgentScopeUiRenderTool;
import com.ac.runtime.agentscope.AgentScopeUiUpdateTool;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.agent.Agent;
import io.agentscope.core.model.Model;
import io.agentscope.core.model.transport.HttpTransportConfig;
import io.agentscope.core.model.transport.HttpVersion;
import io.agentscope.core.model.transport.JdkHttpTransport;
import io.agentscope.core.state.AgentStateStore;
import io.agentscope.core.tool.Toolkit;
import io.agentscope.extensions.model.openai.OpenAIChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;

@Configuration(proxyBeanMethods = false)
public class AgentScopeRuntimeConfiguration {
    @Bean
    @ConditionalOnMissingBean(Toolkit.class)
    Toolkit agentScopeToolkit(AgentScopeMcpRegistry mcp, AgentScopeUiRenderTool uiRender,
                              AgentScopeUiUpdateTool uiUpdate) {
        Toolkit toolkit = new Toolkit();
        mcp.tools().forEach(toolkit::registerAgentTool);
        toolkit.registerAgentTool(uiRender);
        toolkit.registerAgentTool(uiUpdate);
        return toolkit;
    }

    @Bean
    @ConditionalOnMissingBean(Model.class)
    Model agentScopeModel(
            @Value("${ac.agentscope.model.api-key:}") String apiKey,
            @Value("${ac.agentscope.model.name}") String modelName,
            @Value("${ac.agentscope.model.base-url}") String baseUrl,
            @Value("${ac.agentscope.model.endpoint-path:/chat/completions}") String endpointPath,
            @Value("${ac.agentscope.model.http-version:HTTP_1_1}") HttpVersion httpVersion) {
        JdkHttpTransport transport = JdkHttpTransport.builder()
                .config(HttpTransportConfig.builder().httpVersion(httpVersion).build())
                .build();
        return OpenAIChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .baseUrl(baseUrl)
                .endpointPath(endpointPath)
                .httpTransport(transport)
                .stream(true)
                .build();
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnMissingBean(Agent.class)
    ReActAgent agentScopeAgent(
            Model model, Toolkit toolkit, AgentScopeRichMiddleware middleware,
            ObjectProvider<AgentStateStore> stateStore,
            @Value("${ac.agentscope.agent.name:ac-rich-agent}") String name,
            @Value("${ac.agentscope.agent.system-prompt}") String systemPrompt) {
        ReActAgent.Builder builder = ReActAgent.builder()
                .name(name)
                .sysPrompt(systemPrompt)
                .model(model)
                .toolkit(toolkit)
                .middleware(middleware);
        AgentStateStore configuredStore = stateStore.getIfAvailable();
        if (configuredStore != null) builder.stateStore(configuredStore);
        return builder.build();
    }
}
