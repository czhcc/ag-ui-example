package com.ac.agui.protocol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;


import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** 验证 AG-UI 运行请求的解码与输入约束。 */
class AgUiRunInputDecoderTest {
    @Test
    void decodesCompleteWireModelIntoOfficialTypes() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        var input = new AgUiRunInputDecoder(mapper).decode(mapper.readTree("""
                {
                  "threadId":"thread-1",
                  "runId":"run-2",
                  "parentRunId":"run-1",
                  "state":{"route":"/sales"},
                  "messages":[{"id":"m1","role":"user","content":"hello"}],
                  "tools":[{"name":"client_lookup","description":"lookup",
                    "parameters":{"type":"object","properties":{},"required":[]}}],
                  "context":[{"description":"page","value":"sales"}],
                  "forwardedProps":{"locale":"zh-CN","tenantId":"must-not-win"},
                  "resume":[]
                }
                """));

        assertEquals("run-1", input.parentRunId());
        assertTrue(input.input().getMessages().getFirst().isUserMessage());
        assertTrue(input.input().getTools().isEmpty());
        assertEquals(Map.of("locale", "zh-CN"), input.input().getForwardedProps());
        assertEquals("run-2", input.input().getRunId());
    }
    @Test
    void dropsUnsupportedMediaInOrderAndRejectsForbiddenSourcesAndRoles() throws Exception {
        var mapper = new ObjectMapper();
        var decoder = new AgUiRunInputDecoder(mapper);
        String mixed = """
                {"threadId":"t","runId":"r","protocolVersion":"1.0","messages":[
                  {"id":"m","role":"user","content":[{"type":"text","text":"first "},
                  {"type":"image","source":{"type":"url","value":"https://example.invalid/image"}},
                  {"type":"text","text":"second"}]}],
                  "state":{"selection":"visible","tenantId":"spoof"}}
                """;
        var input = decoder.decode(mapper.readTree(mixed));
        assertEquals("first second", input.input().getMessages().getFirst().getTextContent());
        assertEquals(Map.of("selection", "visible"), input.input().getState());
        assertThrows(AgUiProtocolException.class, () -> decoder.decode(mapper.readTree(mixed.replace("https:", "file:"))));
        assertThrows(AgUiProtocolException.class, () -> decoder.decode(mapper.readTree(mixed.replace("\"url\"", "\"unknown\""))));
        for (String role : new String[]{"system", "developer"}) {
            assertThrows(AgUiProtocolException.class, () -> decoder.decode(mapper.readTree(mixed.replace("\"user\"", "\"" + role + "\""))));
        }
    }
}
