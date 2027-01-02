package me.chester.minitruco.android;

/* SPDX-License-Identifier: BSD-3-Clause */
/* Copyright © 2005-2023 Carlos Duarte do Nascimento "Chester" <cd@pobox.com> */

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.SharedPreferences;

import org.junit.jupiter.api.Test;

import java.util.Map;

class PreferenciasBackupAgentTest {

    @Test
    void testDescartaSoAsNaoPreservadas() {
        SharedPreferences preferences = mock(SharedPreferences.class);
        SharedPreferences.Editor editor = mock(SharedPreferences.Editor.class, RETURNS_SELF);
        when(preferences.edit()).thenReturn(editor);
        doReturn(Map.of(
            "statVitorias", 42,
            "statDerrotas", 17,
            "statPartidas", 60,
            "nome_multiplayer", "joselito",
            "modo", "M",
            "valeUm", true,
            "opcaoFutura", "x"
        )).when(preferences).getAll();

        PreferenciasBackupAgent.descartaNaoPreservadas(preferences);

        verify(editor).remove("valeUm");
        verify(editor).remove("opcaoFutura");
        verify(editor, times(2)).remove(anyString());
        verify(editor).commit();
    }
}
