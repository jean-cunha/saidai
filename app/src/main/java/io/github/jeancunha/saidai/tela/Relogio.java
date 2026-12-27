package io.github.jeancunha.saidai.tela;

import androidx.fragment.app.FragmentManager;

import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.util.function.IntConsumer;

/** Seletor de horário em 24 horas. */
final class Relogio {

    private Relogio() { }

    static void escolher(FragmentManager telas, int minutos, IntConsumer aoEscolher) {
        MaterialTimePicker seletor = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(minutos / 60).setMinute(minutos % 60).build();
        seletor.addOnPositiveButtonClickListener(
                v -> aoEscolher.accept(seletor.getHour() * 60 + seletor.getMinute()));
        seletor.show(telas, "relogio");
    }
}
