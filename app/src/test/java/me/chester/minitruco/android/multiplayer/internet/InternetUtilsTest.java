package me.chester.minitruco.android.multiplayer.internet;

/* SPDX-License-Identifier: BSD-3-Clause */
/* Copyright © 2005-2023 Carlos Duarte do Nascimento "Chester" <cd@pobox.com> */

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;

import me.chester.minitruco.android.PreferenceUtils;

class InternetUtilsTest {

    private MockedStatic<PreferenceUtils> mockPreferenceUtils;
    private MockedConstruction<URL> urlMockedConstruction;

    @AfterEach
    public void afterEach() {
        if (mockPreferenceUtils != null) {
            mockPreferenceUtils.close();
        }
        if (urlMockedConstruction != null) {
            urlMockedConstruction.close();
        }
    }

    void mockModo(String value, String... values) {
        if (mockPreferenceUtils != null) {
            mockPreferenceUtils.close();
        }
        mockPreferenceUtils = mockStatic(PreferenceUtils.class);
        mockPreferenceUtils.when(() -> PreferenceUtils.getLetraDoModo(any())).thenReturn(value, values);
    }

    void mockAguardando(String modo) {
        if (urlMockedConstruction != null) {
            urlMockedConstruction.close();
        }
        urlMockedConstruction = mockConstruction(URL.class, (theMock, context) -> {
            HttpURLConnection mockHttpURLConnection = mock(HttpURLConnection.class);
            when(theMock.openConnection()).thenReturn((URLConnection) mockHttpURLConnection);
            when(mockHttpURLConnection.getInputStream()).thenReturn(new ByteArrayInputStream((
                "OK\n" +
                    "ONLINE 123\n" +
                    (modo != null ? "AGUARDANDO " + modo + "\n" : "") +
                    "K 12342342342\n"
            ).getBytes()));
        });
    }

    @Test
    void testPromoveJogoInternetSoETrueSeTemSalaAguardandoNoModoAtual() {
        mockAguardando("M");
        mockModo("M", "P", "L");
        assertTrue(InternetUtils.isPromoveJogoInternet(null, true));
        assertFalse(InternetUtils.isPromoveJogoInternet(null, true));
        assertFalse(InternetUtils.isPromoveJogoInternet(null, true));

        mockAguardando("ML");
        mockModo("M", "P", "L");
        assertTrue(InternetUtils.isPromoveJogoInternet(null, true));
        assertFalse(InternetUtils.isPromoveJogoInternet(null, true));
        assertTrue(InternetUtils.isPromoveJogoInternet(null, true));

        mockAguardando("");
        mockModo("M", "P", "L");
        assertFalse(InternetUtils.isPromoveJogoInternet(null, true));
        assertFalse(InternetUtils.isPromoveJogoInternet(null, true));
        assertFalse(InternetUtils.isPromoveJogoInternet(null, true));
    }

    @Test
    void testPromoveJogoInternetIgnoraSeNaoTiverInfoDeAguardandoNoStatus() {
        mockAguardando(null);
        mockModo("M", "P", "L");
        assertFalse(InternetUtils.isPromoveJogoInternet(null, true));
        assertFalse(InternetUtils.isPromoveJogoInternet(null, true));
        assertFalse(InternetUtils.isPromoveJogoInternet(null, true));
    }

    @Test
    void testPromoveJogoInternetNaoPromoveDuasVezesSeNaoPedirRepeticao() {
        mockAguardando("M");
        mockModo("M", "M", "M");
        assertTrue(InternetUtils.isPromoveJogoInternet(null, false));
        assertFalse(InternetUtils.isPromoveJogoInternet(null, false));
        assertFalse(InternetUtils.isPromoveJogoInternet(null, false));
    }

    @Test
    void testIniciaProtocoloMiniTrucoPedeUpgradeEConsomeOsCabecalhos() throws IOException {
        BufferedReader in = new BufferedReader(new StringReader(
            "HTTP/1.1 101 Switching Protocols\r\nUpgrade: minitruco\r\nConnection: Upgrade\r\n\r\nW\n"));
        StringWriter out = new StringWriter();
        InternetUtils.iniciaProtocoloMiniTruco(in, new PrintWriter(out), "servidor");
        assertEquals("GET /conectar HTTP/1.1\r\nHost: servidor\r\nUpgrade: minitruco\r\nConnection: Upgrade\r\n\r\n", out.toString());
        assertEquals("W", in.readLine());
    }

    @Test
    void testIniciaProtocoloMiniTrucoFalhaSemRespostaCompletaDe101() {
        for (String resposta : new String[]{"", "HTTP/1.1 404 NOT FOUND\r\n\r\n", "HTTP/1.1 101 Switching Protocols\r\n"}) {
            BufferedReader in = new BufferedReader(new StringReader(resposta));
            assertThrows(IOException.class, () -> InternetUtils.iniciaProtocoloMiniTruco(
                in, new PrintWriter(new StringWriter()), "servidor"), resposta);
        }
    }
}
