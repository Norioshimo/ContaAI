package xyz.orioportfolio.contaai.modules.companies.application.query;

import xyz.orioportfolio.contaai.shared.util.PageQuery;

/** @param q texto a buscar en nombre, razón social o identificador fiscal; null = todas */
public record ListCompaniesQuery(String q, PageQuery page) {
}
