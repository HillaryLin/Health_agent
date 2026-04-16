package com.example.healthagent.rag;

import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class DeterministicEmbeddingService implements EmbeddingService {

    public static final int DIMENSION = 128;

    private static final List<String> SLEEP_ALIASES = List.of("睡眠", "失眠", "深睡", "作息", "入睡", "熬夜");
    private static final List<String> HEART_RATE_ALIASES = List.of("心率", "静息心率", "脉搏", "心跳");
    private static final List<String> ACTIVITY_ALIASES = List.of("运动", "活动", "步数", "久坐", "锻炼");
    private static final List<String> SPO2_ALIASES = List.of("血氧", "spo2", "氧饱和");
    private static final List<String> RULE_ALIASES = List.of("规则", "边界", "定义", "阈值", "不做诊断");
    private static final List<String> SUGGESTION_ALIASES = List.of("建议", "改善", "模板", "提醒", "计划");

    @Override
    public double[] embed(String text) {
        double[] vector = new double[DIMENSION];
        if (!StringUtils.hasText(text)) {
            return vector;
        }

        String normalizedText = normalize(text);
        addCharacterFeatures(vector, normalizedText);
        addNgramFeatures(vector, normalizedText, 2, 1.4);
        addNgramFeatures(vector, normalizedText, 3, 1.1);
        addSemanticAnchor(vector, normalizedText, "topic:sleep", SLEEP_ALIASES);
        addSemanticAnchor(vector, normalizedText, "topic:heart_rate", HEART_RATE_ALIASES);
        addSemanticAnchor(vector, normalizedText, "topic:activity", ACTIVITY_ALIASES);
        addSemanticAnchor(vector, normalizedText, "topic:spo2", SPO2_ALIASES);
        addSemanticAnchor(vector, normalizedText, "doc:rule", RULE_ALIASES);
        addSemanticAnchor(vector, normalizedText, "doc:suggestion", SUGGESTION_ALIASES);

        normalizeVector(vector);
        return vector;
    }

    private String normalize(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }

    private void addCharacterFeatures(double[] vector, String text) {
        text.codePoints()
            .filter(Character::isLetterOrDigit)
            .forEach(codePoint -> addToken(vector, new String(Character.toChars(codePoint)), 1.0));
    }

    private void addNgramFeatures(double[] vector, String text, int ngramSize, double weight) {
        if (text.length() < ngramSize) {
            return;
        }
        for (int index = 0; index <= text.length() - ngramSize; index++) {
            addToken(vector, text.substring(index, index + ngramSize), weight);
        }
    }

    private void addSemanticAnchor(double[] vector, String text, String anchor, List<String> aliases) {
        boolean matched = aliases.stream().anyMatch(text::contains);
        if (matched) {
            addToken(vector, anchor, 5.0);
        }
    }

    private void addToken(double[] vector, String token, double weight) {
        int index = Math.floorMod(token.hashCode(), vector.length);
        vector[index] += weight;
    }

    private void normalizeVector(double[] vector) {
        double sum = 0.0;
        for (double value : vector) {
            sum += value * value;
        }
        if (sum == 0.0) {
            return;
        }
        double norm = Math.sqrt(sum);
        for (int index = 0; index < vector.length; index++) {
            vector[index] = vector[index] / norm;
        }
    }
}
