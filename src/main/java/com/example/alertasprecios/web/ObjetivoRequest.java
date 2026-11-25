package com.example.alertasprecios.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record ObjetivoRequest(@NotNull @Positive BigDecimal precioObjetivo) {
}
