package me.chester.minitruco.core;

/* SPDX-License-Identifier: BSD-3-Clause */
/* Copyright © 2005-2023 Carlos Duarte do Nascimento "Chester" <cd@pobox.com> */

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SituacaoJogoTest {

    private static final int NOSSA = 2;
    private static final int DELES = 1;
    private static final int EMPATE = 3;

    /**
     * Cria uma situação vista pelo jogador 4 (parceiro do 2), com manilha 4
     *
     * @param resultadoPrimeira resultado da primeira rodada
     * @param mao               cartas na mão do jogador 4, separadas por espaço
     * @param mesa              cartas jogadas na rodada pelos jogadores 1 a 4
     *                          (null para quem não jogou)
     */
    static SituacaoJogo criaSituacao(int rodada, int resultadoPrimeira, String mao, String... mesa) {
        SituacaoJogo s = new SituacaoJogo();
        s.posJogador = 4;
        s.posJogadorQueAbriuRodada = 1;
        s.posJogadorPedindoAumento = 3;
        s.numRodadaAtual = rodada;
        s.resultadoRodada[0] = resultadoPrimeira;
        s.manilha = '4';
        s.baralhoSujo = true;
        s.valorMao = 1;
        s.valorProximaAposta = 3;
        for (int i = 0; i < mesa.length; i++) {
            if (mesa[i] != null) {
                s.cartasJogadas[rodada - 1][i] = new Carta(mesa[i]);
            }
        }
        String[] cartas = mao.split(" ");
        s.cartasJogador = new Carta[cartas.length];
        for (int i = 0; i < cartas.length; i++) {
            s.cartasJogador[i] = new Carta(cartas[i]);
        }
        return s;
    }

    @Test
    void testMaoNuncaEstaPerdidaNaPrimeiraRodada() {
        assertFalse(criaSituacao(1, 0, "5p 6p 7p", "4p", "5o", null, null).isMaoPerdida());
    }

    @Test
    void testMaoNaoEstaPerdidaNaSegundaRodadaSeAPrimeiraFoiNossa() {
        assertFalse(criaSituacao(2, NOSSA, "5p 6p", "4p", "5o", null, null).isMaoPerdida());
    }

    @Test
    void testMaoPerdidaQuandoNaoDaParaSuperarAMesa() {
        assertTrue(criaSituacao(2, DELES, "4o 3p", "4e", "5o", null, null).isMaoPerdida());
        assertTrue(criaSituacao(2, EMPATE, "4o 3p", "4e", "5o", null, null).isMaoPerdida());
        assertTrue(criaSituacao(3, NOSSA, "4o", "4e", "5o", null, null).isMaoPerdida());
        assertTrue(criaSituacao(3, DELES, "4o", "4e", "5o", null, null).isMaoPerdida());
    }

    @Test
    void testMaoNaoEstaPerdidaSeTenhoCartaParaVirar() {
        assertFalse(criaSituacao(2, DELES, "5p 4c", "4e", "5o", null, null).isMaoPerdida());
        assertFalse(criaSituacao(3, DELES, "4c", "4e", "5o", null, null).isMaoPerdida());
    }

    @Test
    void testMaoNaoEstaPerdidaSeOParceiroEstaGanhando() {
        assertFalse(criaSituacao(3, DELES, "5p", "4e", "4c", null, null).isMaoPerdida());
    }

    @Test
    void testMaoNaoEstaPerdidaSeOParceiroAindaNaoJogou() {
        SituacaoJogo s = criaSituacao(3, DELES, "5p", null, null, "4e", null);
        s.posJogadorQueAbriuRodada = 3;
        s.posJogadorPedindoAumento = 1;
        assertFalse(s.isMaoPerdida());
    }

    @Test
    void testEmpateSoPerdeAMaoSeAPrimeiraFoiDeles() {
        assertTrue(criaSituacao(2, DELES, "3p 5p", "3c", "5o", null, null).isMaoPerdida());
        assertTrue(criaSituacao(3, DELES, "3p", "3c", "5o", null, null).isMaoPerdida());
        assertFalse(criaSituacao(2, EMPATE, "3p 5p", "3c", "5o", null, null).isMaoPerdida());
        assertFalse(criaSituacao(3, NOSSA, "3p", "3c", "5o", null, null).isMaoPerdida());
        assertFalse(criaSituacao(3, EMPATE, "3p", "3c", "5o", null, null).isMaoPerdida());
    }

    @Test
    void testCartaNaMaoNaoContaSeJaJogueiNestaRodada() {
        SituacaoJogo s = criaSituacao(2, DELES, "4p", null, "5o", "4e", "3p");
        s.posJogadorQueAbriuRodada = 2;
        s.posJogadorPedindoAumento = 1;
        assertTrue(s.isMaoPerdida());
    }

    @Test
    void testCartaFechadaNaoVenceNada() {
        SituacaoJogo s = criaSituacao(3, DELES, "5p", "6c", "4p", null, null);
        s.cartasJogadas[2][1].setFechada(true);
        assertTrue(s.isMaoPerdida());
    }
}
