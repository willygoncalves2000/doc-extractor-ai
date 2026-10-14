package com.willy.tcc.doc_extractor_ai.service;

import com.willy.tcc.doc_extractor_ai.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Le registros CSV com campos entre aspas e delimitador regional. */
@Component
class CsvRecordParser {

    List<List<String>> parse(String content) {
        if (content == null || content.isBlank()) {
            throw new BadRequestException("O CSV esta vazio");
        }

        String normalized = content.startsWith("\uFEFF") ? content.substring(1) : content;
        char delimiter = detectDelimiter(normalized);
        List<List<String>> records = new ArrayList<>();
        List<String> record = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;

        for (int index = 0; index < normalized.length(); index++) {
            char current = normalized.charAt(index);

            if (current == '"') {
                if (quoted && index + 1 < normalized.length() && normalized.charAt(index + 1) == '"') {
                    cell.append('"');
                    index++;
                } else {
                    quoted = !quoted;
                }
            } else if (!quoted && current == delimiter) {
                record.add(cell.toString());
                cell.setLength(0);
            } else if (!quoted && (current == '\n' || current == '\r')) {
                if (current == '\r' && index + 1 < normalized.length() && normalized.charAt(index + 1) == '\n') {
                    index++;
                }
                record.add(cell.toString());
                addNonEmptyRecord(records, record);
                record = new ArrayList<>();
                cell.setLength(0);
            } else {
                cell.append(current);
            }
        }

        if (quoted) {
            throw new BadRequestException("CSV invalido: campo entre aspas nao foi fechado");
        }

        if (!record.isEmpty() || !cell.isEmpty()) {
            record.add(cell.toString());
            addNonEmptyRecord(records, record);
        }

        if (records.isEmpty()) {
            throw new BadRequestException("O CSV nao possui cabecalho nem linhas de dados");
        }
        return records;
    }

    private char detectDelimiter(String content) {
        boolean quoted = false;
        int commas = 0;
        int semicolons = 0;

        for (int index = 0; index < content.length(); index++) {
            char current = content.charAt(index);
            if (current == '"') {
                if (quoted && index + 1 < content.length() && content.charAt(index + 1) == '"') {
                    index++;
                } else {
                    quoted = !quoted;
                }
            } else if (!quoted && (current == '\r' || current == '\n')) {
                break;
            } else if (!quoted && current == ',') {
                commas++;
            } else if (!quoted && current == ';') {
                semicolons++;
            }
        }
        return semicolons > commas ? ';' : ',';
    }

    private void addNonEmptyRecord(List<List<String>> records, List<String> record) {
        if (record.stream().anyMatch(value -> !value.isBlank())) {
            records.add(List.copyOf(record));
        }
    }
}
