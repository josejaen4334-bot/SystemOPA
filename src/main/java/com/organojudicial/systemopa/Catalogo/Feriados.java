package com.organojudicial.systemopa.Catalogo;

import java.time.LocalDate;

/** Feriados nacionales de Panamá: fijos, Carnaval (lunes y martes) y Viernes Santo. */
public final class Feriados {
    private Feriados() {}

    /** Nombre del feriado, o null si es un día hábil. */
    public static String nombre(LocalDate f) {
        int m = f.getMonthValue(), d = f.getDayOfMonth();
        if (m == 1 && d == 1) return "Año Nuevo";
        if (m == 1 && d == 9) return "Día de los Mártires";
        if (m == 5 && d == 1) return "Día del Trabajo";
        if (m == 11 && d == 3) return "Separación de Panamá de Colombia";
        if (m == 11 && d == 4) return "Día de los Símbolos Patrios";
        if (m == 11 && d == 10) return "Primer Grito de Independencia";
        if (m == 11 && d == 28) return "Independencia de Panamá de España";
        if (m == 12 && d == 8) return "Día de las Madres";
        if (m == 12 && d == 25) return "Navidad";
        LocalDate pascua = pascua(f.getYear());
        if (f.equals(pascua.minusDays(48))) return "Lunes de Carnaval";
        if (f.equals(pascua.minusDays(47))) return "Martes de Carnaval";
        if (f.equals(pascua.minusDays(2))) return "Viernes Santo";
        return null;
    }

    /** Domingo de Pascua (algoritmo gregoriano anónimo). */
    static LocalDate pascua(int anio) {
        int a = anio % 19, b = anio / 100, c = anio % 100, d = b / 4, e = b % 4;
        int f = (b + 8) / 25, g = (b - f + 1) / 3, h = (19 * a + b - d - g + 15) % 30;
        int i = c / 4, k = c % 4, l = (32 + 2 * e + 2 * i - h - k) % 7, m = (a + 11 * h + 22 * l) / 451;
        int mes = (h + l - 7 * m + 114) / 31, dia = ((h + l - 7 * m + 114) % 31) + 1;
        return LocalDate.of(anio, mes, dia);
    }
}
