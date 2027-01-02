package me.chester.minitruco.android;

/* SPDX-License-Identifier: BSD-3-Clause */
/* Copyright © 2005-2023 Carlos Duarte do Nascimento "Chester" <cd@pobox.com> */

import android.annotation.SuppressLint;
import android.app.backup.BackupAgent;
import android.app.backup.BackupDataInput;
import android.app.backup.BackupDataOutput;
import android.content.SharedPreferences;
import android.os.ParcelFileDescriptor;

import androidx.preference.PreferenceManager;

import java.util.Arrays;
import java.util.List;

/**
 * Depois que o Android restaura um backup (ao reinstalar ou trocar de
 * celular), mantém só as preferências que são da pessoa, e não do aparelho.
 * <p>
 * As outras (inclusive as que forem criadas no futuro) voltam ao valor
 * inicial, para não trazer de volta uma opção que esteja causando problema.
 */
public class PreferenciasBackupAgent extends BackupAgent {

    private static final List<String> CHAVES_PRESERVADAS = Arrays.asList(
        "statVitorias", "statDerrotas", "statPartidas", "nome_multiplayer", "modo"
    );

    @Override
    public void onRestoreFinished() {
        descartaNaoPreservadas(PreferenceManager.getDefaultSharedPreferences(this));
    }

    @SuppressLint("ApplySharedPref")
    static void descartaNaoPreservadas(SharedPreferences preferences) {
        SharedPreferences.Editor editor = preferences.edit();
        for (String chave : preferences.getAll().keySet()) {
            if (!CHAVES_PRESERVADAS.contains(chave)) {
                editor.remove(chave);
            }
        }
        // O processo pode ser encerrado logo após a restauração, daí não usar apply()
        editor.commit();
    }

    // Obrigatórios, mas só usados no backup chave/valor (usamos o automático,
    // vide fullBackupOnly no manifest)

    @Override
    public void onBackup(ParcelFileDescriptor oldState, BackupDataOutput data,
                         ParcelFileDescriptor newState) {
    }

    @Override
    public void onRestore(BackupDataInput data, int appVersionCode,
                          ParcelFileDescriptor newState) {
    }
}
