package org.diploma;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EmulatorTest {
    private Emulator emulator;
    private HttpURLConnection mockConnection;
    private ByteArrayOutputStream mockOutputStream;

    @BeforeEach
    void setUp() throws Exception {
        emulator = Mockito.spy(new Emulator("device1", "pass123", "http://localhost:8080"));

        mockConnection = mock(HttpURLConnection.class);
        mockOutputStream = new ByteArrayOutputStream();

        when(mockConnection.getOutputStream()).thenReturn(mockOutputStream);

        doReturn(mockConnection).when(emulator).createConnection(anyString());
    }

    @Test
    void testLogin_Success() throws Exception {
        String mockJsonResponse = "{\"token\":\"test_jwt_token_123\"}";
        ByteArrayInputStream mockInputStream = new ByteArrayInputStream(mockJsonResponse.getBytes(StandardCharsets.UTF_8));

        when(mockConnection.getResponseCode()).thenReturn(200);
        when(mockConnection.getInputStream()).thenReturn(mockInputStream);

        emulator.login();

        assertEquals("test_jwt_token_123", emulator.getJwtToken());

        String sentPayload = mockOutputStream.toString(StandardCharsets.UTF_8);
        assertTrue(sentPayload.contains("\"username\":\"device1\""));
        assertTrue(sentPayload.contains("\"password\":\"pass123\""));
    }

    @Test
    void testSendData_WithValidToken_SendsMetrics() throws Exception {
        String mockJsonResponse = "{\"token\":\"test_jwt_token_123\"}";
        ByteArrayInputStream mockInputStream = new ByteArrayInputStream(mockJsonResponse.getBytes(StandardCharsets.UTF_8));

        when(mockConnection.getResponseCode()).thenReturn(200).thenReturn(201);
        when(mockConnection.getInputStream()).thenReturn(mockInputStream);

        emulator.login();
        mockOutputStream.reset();

        emulator.sendData();

        verify(mockConnection, atLeastOnce()).setRequestProperty("Authorization", "Bearer test_jwt_token_123");

        String sentPayload = mockOutputStream.toString(StandardCharsets.UTF_8);
        assertTrue(sentPayload.contains("smokeLevel"));
        assertTrue(sentPayload.contains("gasLevel"));
        assertTrue(sentPayload.contains("radiationLevel"));
    }
}
