package com.iba.dto;

/** Contagens por oferta. Nenhum identificador de pessoa ou de matrícula sai da consulta. */
public record IndicadoresDTO(Long cursoId, String curso, Integer ano, Integer semestre,
                             Long total, Long aprovadas, Long reprovadas, Long cursando, Long trancadas) {}
