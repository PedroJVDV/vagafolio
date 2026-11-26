package com.vagafolio.ingestion.service;

import com.vagafolio.events.enums.JobLevel;
import com.vagafolio.events.enums.WorkMode;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Serviço de classificação e filtragem prioritária de vagas:
 * prioriza São Paulo capital ou 100% Remoto e níveis Estágio/Júnior.
 */
@Service
public class JobPriorityFilterService {

    private static final List<String> INTERIOR_OR_METRO_CITIES = List.of(
            "campinas", "sao jose dos campos", "sao jose do rio preto", "ribeirao preto",
            "sorocaba", "santos", "guarulhos", "osasco", "barueri", "alphaville",
            "santo andre", "sao bernardo", "sao caetano", "jundiai", "piracicaba",
            "bauru", "franca", "araraquara", "presidente prudente", "marilia",
            "americana", "indaiatuba", "itu", "taubate", "limeira", "rio claro",
            "mogi das cruzes", "suzano", "cotia", "taboao", "diadema", "maua",
            "carapicuiba", "atibaia", "braganca paulista", "botucatu", "sao carlos",
            "sumare", "hortolandia", "valinhos", "vinhedo", "paulinia", "jacarei",
            "praia grande", "guaruja", "sao vicente"
    );

    private static final Pattern OTHER_STATE_PATTERN = Pattern.compile(
            "(?:^|[\\s,\\-/\\(])(ac|al|ap|am|ba|ce|df|es|go|ma|mt|ms|mg|pa|pb|pr|pe|pi|rj|rn|rs|ro|rr|sc|se|to)(?:$|[\\s,\\-/\\)])"
    );

    private static final Pattern SP_TOKEN_PATTERN = Pattern.compile(
            "(?:^|[\\s,\\-/\\(])sp(?:$|[\\s,\\-/\\)])"
    );

    private static final Pattern ESTAGIO_PATTERN = Pattern.compile(
            "\\b(estagio|estagiario|estagiaria|intern|internship|trainee)\\b"
    );

    private static final Pattern JUNIOR_PATTERN = Pattern.compile(
            "\\b(junior|jr|entry[\\s\\-]?level|associate|assistente)\\b"
    );

    private static final Pattern SENIOR_PATTERN = Pattern.compile(
            "\\b(senior|sr|staff|principal|specialist|especialista|tech lead|lead)\\b"
    );

    private static final Pattern PLENO_PATTERN = Pattern.compile(
            "\\b(pleno|mid[\\s\\-]?level|middle)\\b"
    );

    public boolean isSpCapital(String location) {
        if (location == null || location.isBlank()) {
            return false;
        }
        String normalized = normalize(location);

        for (String excludedCity : INTERIOR_OR_METRO_CITIES) {
            if (normalized.contains(excludedCity)) {
                return false;
            }
        }

        if (OTHER_STATE_PATTERN.matcher(normalized).find() && !normalized.contains("sao paulo")) {
            return false;
        }

        if (normalized.contains("sao paulo")) {
            return true;
        }

        // Aceita "SP" isolado apenas se não houver menção a outro estado
        return SP_TOKEN_PATTERN.matcher(normalized).find()
                && !OTHER_STATE_PATTERN.matcher(normalized).find();
    }

    public WorkMode classifyWorkMode(String rawWorkMode, String title, String description, String location) {
        String combined = normalize(
                safe(rawWorkMode) + " " + safe(title) + " " + safe(location) + " " + safe(description)
        );

        if (combined.contains("hibrido") || combined.contains("hybrid")) {
            return WorkMode.HIBRIDO;
        }
        if (combined.contains("100% remoto") || combined.contains("totalmente remoto")
                || combined.contains("remoto") || combined.contains("remote")
                || combined.contains("home office") || combined.contains("anywhere")) {
            return WorkMode.REMOTO;
        }
        return WorkMode.PRESENCIAL;
    }

    public JobLevel classifyJobLevel(String title, String description) {
        String titleNorm = normalize(safe(title));
        String descNorm = normalize(safe(description));

        // Título tem precedência para evitar falso positivo na descrição (ex: "trabalhe com sêniores")
        if (ESTAGIO_PATTERN.matcher(titleNorm).find()) {
            return JobLevel.ESTAGIO;
        }
        if (JUNIOR_PATTERN.matcher(titleNorm).find()) {
            return JobLevel.JUNIOR;
        }
        if (PLENO_PATTERN.matcher(titleNorm).find()) {
            return JobLevel.PLENO;
        }
        if (SENIOR_PATTERN.matcher(titleNorm).find()) {
            return JobLevel.SENIOR;
        }

        if (ESTAGIO_PATTERN.matcher(descNorm).find()) {
            return JobLevel.ESTAGIO;
        }
        if (JUNIOR_PATTERN.matcher(descNorm).find()) {
            return JobLevel.JUNIOR;
        }
        if (PLENO_PATTERN.matcher(descNorm).find()) {
            return JobLevel.PLENO;
        }
        if (SENIOR_PATTERN.matcher(descNorm).find()) {
            return JobLevel.SENIOR;
        }

        return JobLevel.OUTRO;
    }

    /**
     * Prioriza vagas em São Paulo capital ou 100% remotas e nos níveis Estágio ou Júnior.
     */
    public boolean isPriorityTarget(String location, WorkMode workMode, JobLevel level) {
        boolean locationOrModeOk = isSpCapital(location) || workMode == WorkMode.REMOTO;
        boolean levelOk = level == JobLevel.ESTAGIO || level == JobLevel.JUNIOR;
        return locationOrModeOk && levelOk;
    }

    private String normalize(String input) {
        String decomposed = Normalizer.normalize(input, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
