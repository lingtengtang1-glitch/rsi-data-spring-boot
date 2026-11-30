package com.horsecoder.common.whuTalent.core.flow.experience;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * 人工编排经验库：从 {@code skill-data/experience/} 加载规则、正例、反例。
 * <p>
 * 目录结构：
 * <pre>
 * experience/
 * ├─ rules.md
 * ├─ patterns/*.json        正例
 * └─ antipatterns/*.json    反例
 * </pre>
 * 修改卡片后调用 {@link #reload()} 即可热更新，不必重启。
 */
@Component
public class ExperienceStore {

    private volatile List<ExperienceCard> patterns = new ArrayList<ExperienceCard>();
    private volatile List<AntiPatternCard> antiPatterns = new ArrayList<AntiPatternCard>();
    private volatile String rules = "";
    private volatile String lastError = "";
    private volatile long loadedAt = 0L;

    @PostConstruct
    public void init() {
        reload();
    }

    /** 重新加载磁盘上的经验库 */
    public synchronized void reload() {
        File dir = new File(SkillPaths.root(), "experience");
        List<String> errors = new ArrayList<String>();

        List<ExperienceCard> newPatterns = new ArrayList<ExperienceCard>();
        File patternDir = new File(dir, "patterns");
        for (File f : listJson(patternDir)) {
            try {
                newPatterns.add(parsePattern(f));
            } catch (Exception e) {
                errors.add(f.getName() + ": " + e.getMessage());
            }
        }

        List<AntiPatternCard> newAntis = new ArrayList<AntiPatternCard>();
        File antiDir = new File(dir, "antipatterns");
        for (File f : listJson(antiDir)) {
            try {
                newAntis.add(parseAnti(f));
            } catch (Exception e) {
                errors.add(f.getName() + ": " + e.getMessage());
            }
        }

        String newRules = "";
        File rulesFile = new File(dir, "rules.md");
        if (rulesFile.isFile()) {
            try {
                newRules = new String(Files.readAllBytes(rulesFile.toPath()), StandardCharsets.UTF_8);
            } catch (Exception e) {
                errors.add("rules.md: " + e.getMessage());
            }
        }

        this.patterns = newPatterns;
        this.antiPatterns = newAntis;
        this.rules = newRules;
        this.lastError = join(errors);
        this.loadedAt = System.currentTimeMillis();
    }

    public List<ExperienceCard> getPatterns() {
        return patterns;
    }

    public List<AntiPatternCard> getAntiPatterns() {
        return antiPatterns;
    }

    public String getRules() {
        return rules;
    }

    public String getLastError() {
        return lastError;
    }

    public long getLoadedAt() {
        return loadedAt;
    }

    // ==================== 解析 ====================

    private static ExperienceCard parsePattern(File f) throws Exception {
        JSONObject o = read(f);
        ExperienceCard c = new ExperienceCard();
        c.setId(o.getString("id"));
        c.setTitle(o.getString("title"));
        c.setKeywords(strings(o.getJSONArray("keywords")));
        c.setSkills(strings(o.getJSONArray("skills")));
        c.setGraphShape(o.getString("graphShape"));
        c.setPitfalls(strings(o.getJSONArray("pitfalls")));
        List<ExperienceCard.Step> steps = new ArrayList<ExperienceCard.Step>();
        JSONArray arr = o.getJSONArray("steps");
        if (arr != null) {
            for (int i = 0; i < arr.size(); i++) {
                JSONObject s = arr.getJSONObject(i);
                steps.add(new ExperienceCard.Step(s.getString("op"), s.getString("why")));
            }
        }
        c.setSteps(steps);
        return c;
    }

    private static AntiPatternCard parseAnti(File f) throws Exception {
        JSONObject o = read(f);
        AntiPatternCard c = new AntiPatternCard();
        c.setId(o.getString("id"));
        c.setFindingCategory(o.getString("finding_category"));
        c.setTitle(o.getString("title"));
        c.setSymptom(o.getString("symptom"));
        c.setKeywords(strings(o.getJSONArray("keywords")));
        List<AntiPatternCard.Cause> causes = new ArrayList<AntiPatternCard.Cause>();
        JSONArray arr = o.getJSONArray("causes");
        if (arr != null) {
            for (int i = 0; i < arr.size(); i++) {
                JSONObject s = arr.getJSONObject(i);
                causes.add(new AntiPatternCard.Cause(s.getString("pattern"), s.getString("fix")));
            }
        }
        c.setCauses(causes);
        JSONObject ex = o.getJSONObject("example");
        if (ex != null) {
            AntiPatternCard.Example e = new AntiPatternCard.Example();
            e.setBad(ex.getString("bad"));
            e.setGood(ex.getString("good"));
            c.setExample(e);
        }
        return c;
    }

    private static JSONObject read(File f) throws Exception {
        String text = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        JSONObject o = JSON.parseObject(text);
        if (o == null) {
            throw new IllegalStateException("不是合法 JSON 对象");
        }
        return o;
    }

    private static List<String> strings(JSONArray arr) {
        List<String> list = new ArrayList<String>();
        if (arr != null) {
            for (int i = 0; i < arr.size(); i++) {
                Object v = arr.get(i);
                if (v != null) {
                    list.add(String.valueOf(v));
                }
            }
        }
        return list;
    }

    private static List<File> listJson(File dir) {
        List<File> list = new ArrayList<File>();
        File[] files = dir.listFiles();
        if (files == null) {
            return list;
        }
        for (File f : files) {
            if (f.isFile() && f.getName().toLowerCase().endsWith(".json")) {
                list.add(f);
            }
        }
        return list;
    }

    private static String join(List<String> list) {
        if (list.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(" | ");
            }
            sb.append(list.get(i));
        }
        return sb.toString();
    }
}
