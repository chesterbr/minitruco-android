package me.chester.minitruco.core;

/* SPDX-License-Identifier: BSD-3-Clause */
/* Copyright © 2005-2023 Carlos Duarte do Nascimento "Chester" <cd@pobox.com> */

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EstrategiaTest {

    private final Estrategia[] estrategias = {new EstrategiaSellani(), new EstrategiaGasparotto()};

    @Test
    void testNaoAceitaTrucoComMaoPerdida() {
        SituacaoJogo s = SituacaoJogoTest.criaSituacao(2, 1, "4o 3p", "4e", "5o", null, null);
        for (Estrategia e : estrategias) {
            assertFalse(e.aceitaTruco(s), e.getClass().getSimpleName());
        }
    }

    @Test
    void testAceitaTrucoSeAindaPodeVirar() {
        SituacaoJogo s = SituacaoJogoTest.criaSituacao(2, 1, "4c 3p", "4e", "5o", null, null);
        for (Estrategia e : estrategias) {
            assertTrue(e.aceitaTruco(s), e.getClass().getSimpleName());
        }
    }
}
