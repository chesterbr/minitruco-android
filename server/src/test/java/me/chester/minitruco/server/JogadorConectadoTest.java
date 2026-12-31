package me.chester.minitruco.server;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.text.MatchesPattern.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;

class JogadorConectadoTest {

    private Socket mockSocket;
    private ByteArrayOutputStream outStream;

    @BeforeEach
    void setUp() throws IOException {
        mockSocket = mock(Socket.class);
        when(mockSocket.getInetAddress()).thenReturn(mock(InetAddress.class));
        when(mockSocket.getInetAddress().getHostAddress()).thenReturn("");
        when(mockSocket.getInputStream()).thenReturn(mock(InputStream.class));
        when(mockSocket.getOutputStream()).thenReturn(mock(OutputStream.class));
    }

    private JogadorConectado setupJogadorComInput(String input) throws IOException {
        ByteArrayInputStream inStream = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        outStream = new ByteArrayOutputStream();
        when(mockSocket.getInputStream()).thenReturn(inStream);
        when(mockSocket.getOutputStream()).thenReturn(outStream);
        return new JogadorConectado(mockSocket);
    }

    @Test
    void testOnFinish() throws InterruptedException {
        JogadorConectado j = new JogadorConectado(mockSocket);
        Thread t = Thread.ofVirtual().unstarted(j);
        final boolean[] chamouOnFinished = new boolean[1];
        chamouOnFinished[0] = false;
        j.setOnFinished((threadPassadaNoCallback) -> {
            chamouOnFinished[0] = true;
            assertEquals(threadPassadaNoCallback, t);
        });
        t.start();
        t.interrupt();
        t.join();
        assertTrue(chamouOnFinished[0]);
    }

    @Test
    void testNovoJogadorTemNomePadrao() {
        JogadorConectado j = new JogadorConectado(mockSocket);
        assertThat(j.getNome(), matchesPattern("^sem_nome_\\d{1,3}$"));
    }

    @Test
    void testConectaViaHttp101() throws IOException {
        JogadorConectado j = setupJogadorComInput("GET /conectar HTTP/1.1\r\nHost: localhost\r\n\r\nN Alice\r\n");
        j.run();
        String output = outStream.toString(StandardCharsets.UTF_8);
        assertTrue(output.startsWith("HTTP/1.1 101 Switching Protocols\r\nUpgrade: minitruco\r\nConnection: Upgrade\r\n\r\n"));
        assertEquals("Alice", j.getNome());
    }

    @Test
    void testStatusViaHttp200() throws IOException {
        JogadorConectado j = setupJogadorComInput("GET /status HTTP/1.1\r\nHost: localhost\r\n\r\n");
        j.run();
        String output = outStream.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("HTTP/1.1 200 OK"));
        assertTrue(output.contains("OK"));
    }

    @Test
    void testRequestDesconhecidoHttp404() throws IOException {
        JogadorConectado j = setupJogadorComInput("GET /desconhecido HTTP/1.1\r\nHost: localhost\r\n\r\n");
        j.run();
        String output = outStream.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("HTTP/1.1 404 NOT FOUND"));
    }

    @Test
    void testConexaoLegadaSemHttp() throws IOException {
        JogadorConectado j = setupJogadorComInput("N Bob\r\n");
        j.run();
        String output = outStream.toString(StandardCharsets.UTF_8);
        assertFalse(output.contains("HTTP/1.1"));
        assertEquals("Bob", j.getNome());
    }

    @Test
    void testKeepaliveNaoEnviadoAntesDoUpgradeOuStatus() throws Exception {
        java.io.PipedOutputStream pos = new java.io.PipedOutputStream();
        java.io.PipedInputStream pis = new java.io.PipedInputStream(pos);

        when(mockSocket.getInputStream()).thenReturn(pis);
        ByteArrayOutputStream outStream = new ByteArrayOutputStream();
        when(mockSocket.getOutputStream()).thenReturn(outStream);

        JogadorConectado j = new JogadorConectado(mockSocket);
        Thread t = Thread.ofVirtual().unstarted(j);
        t.start();

        // Simula cliente lento: espera 2.2 segundos antes de mandar a requisição HTTP
        Thread.sleep(2200);
        pos.write("GET /status HTTP/1.1\r\n\r\n".getBytes(StandardCharsets.UTF_8));
        pos.flush();

        t.join(5000);

        String output = outStream.toString(StandardCharsets.UTF_8);
        assertFalse(output.contains("K "), "Keepalive não deve ser enviado antes de concluir a requisição HTTP");
        assertTrue(output.startsWith("HTTP/1.1 200 OK"));
    }

    @Test
    void testKeepaliveNaoEnviadoAntesDoUpgrade101() throws Exception {
        java.io.PipedOutputStream pos = new java.io.PipedOutputStream();
        java.io.PipedInputStream pis = new java.io.PipedInputStream(pos);

        when(mockSocket.getInputStream()).thenReturn(pis);
        ByteArrayOutputStream outStream = new ByteArrayOutputStream();
        when(mockSocket.getOutputStream()).thenReturn(outStream);

        JogadorConectado j = new JogadorConectado(mockSocket);
        Thread t = Thread.ofVirtual().unstarted(j);
        t.start();

        // Simula cliente lento: espera 2.2s antes de mandar GET /conectar
        Thread.sleep(2200);
        pos.write("GET /conectar HTTP/1.1\r\n\r\n".getBytes(StandardCharsets.UTF_8));
        pos.flush();

        Thread.sleep(500);

        String output = outStream.toString(StandardCharsets.UTF_8);
        assertTrue(output.startsWith("HTTP/1.1 101 Switching Protocols"), "Deveria começar com HTTP/1.1 101 e não com keepalive");

        t.interrupt();
        t.join(2000);
    }

    @Test
    void testClienteQueConectaEFicaMudoEhDesconectado() throws Exception {
        try (ServerSocket servidor = new ServerSocket(0);
             Socket cliente = new Socket(InetAddress.getLoopbackAddress(), servidor.getLocalPort());
             Socket doLadoDoServidor = servidor.accept()) {
            JogadorConectado j = new JogadorConectado(doLadoDoServidor);
            Thread t = Thread.ofPlatform().unstarted(j);
            t.start();

            // O cliente não manda nada; a thread deve terminar sozinha
            t.join(15000);
            boolean continuaViva = t.isAlive();
            if (continuaViva) {
                // Limpeza: sem isso a thread ficaria presa até o fim da JVM
                doLadoDoServidor.close();
                t.join(2000);
            }
            assertFalse(continuaViva, "Cliente que não manda nenhuma linha deve ser desconectado");
        }
    }

    // Ponta a ponta: dois clientes de verdade (via socket local) numa partida
    @Test
    void testQuedaDeConexaoNaoMandaInfoDaSalaDuranteAPartida() throws Exception {
        Sala.limpaSalas();
        try (ServerSocket servidor = new ServerSocket(0);
             Socket ana = new Socket(InetAddress.getLoopbackAddress(), servidor.getLocalPort());
             Socket anaNoServidor = servidor.accept();
             Socket bia = new Socket(InetAddress.getLoopbackAddress(), servidor.getLocalPort());
             Socket biaNoServidor = servidor.accept()) {
            Thread.ofPlatform().daemon().start(new JogadorConectado(anaNoServidor));
            Thread.ofPlatform().daemon().start(new JogadorConectado(biaNoServidor));
            ana.setSoTimeout(5000);
            bia.setSoTimeout(5000);
            BufferedReader daAna = leitor(ana);
            BufferedReader daBia = leitor(bia);
            PrintStream paraAna = new PrintStream(ana.getOutputStream(), true);
            PrintStream paraBia = new PrintStream(bia.getOutputStream(), true);

            paraAna.println("N Ana");
            paraAna.println("E PUB P");
            leAte(daAna, "I ");
            paraBia.println("N Bia");
            paraBia.println("E PUB P");
            leAte(daBia, "I ");
            paraAna.println("Q");
            leAte(daAna, "P ");

            bia.close();
            leAte(daAna, "! T Bia saiu");

            // O servidor espera 2s antes de tirar Bia da sala; aguardamos mais que isso
            ana.setSoTimeout(1000);
            long fim = System.currentTimeMillis() + 3000;
            while (System.currentTimeMillis() < fim) {
                try {
                    String linha = daAna.readLine();
                    assertFalse(linha.startsWith("I "), "Info da sala fecharia o jogo no app: " + linha);
                } catch (SocketTimeoutException e) {
                    // Nada chegou neste intervalo
                }
            }
        }
    }

    private BufferedReader leitor(Socket s) throws IOException {
        return new BufferedReader(new InputStreamReader(s.getInputStream()));
    }

    private void leAte(BufferedReader leitor, String prefixo) throws IOException {
        String linha;
        do {
            linha = leitor.readLine();
        } while (!linha.startsWith(prefixo));
    }
}
