package com.neoutility.util;

import java.time.Duration;
import java.time.Instant;

public final class TimeUtil {
    private TimeUtil() {
    }

    public static String compactDuration(long seconds) {
        if (seconds <= 0) {
            return "agora";
        }
        long days = seconds / 86400;
        if (days > 0) {
            return days == 1 ? "1 dia" : days + " dias";
        }
        long hours = seconds / 3600;
        if (hours > 0) {
            return hours == 1 ? "1 hora" : hours + " horas";
        }
        long minutes = seconds / 60;
        if (minutes > 0) {
            return minutes == 1 ? "1 minuto" : minutes + " minutos";
        }
        return seconds == 1 ? "1 segundo" : seconds + " segundos";
    }

    public static String ago(long epochMillis) {
        if (epochMillis <= 0) {
            return "nunca";
        }
        long seconds = Duration.between(Instant.ofEpochMilli(epochMillis), Instant.now()).getSeconds();
        return "ha " + compactDuration(seconds);
    }
}
