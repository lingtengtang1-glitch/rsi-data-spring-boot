package com.horsecoder.common.whuTalent.core.flow.codegen.catalog;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 可调用方法清单（给大模型看的"能力目录"）。
 * <p>
 * 现在的能力来自外部 JSON：{@code skill-data/catalog/*.json}。
 * 每个技能族一个文件（pdf.json / xlsx.json / pptx.json / tools.json ...），
 * <b>新增技能只需加一条 JSON，不用改 Java 代码</b>，也不会和别人冲突。
 * <p>
 * 每条字段：
 * <pre>
 * {
 *   "id": "pdf.extractTables",
 *   "kind": "skill|tool|formula",
 *   "className": "全类名",
 *   "method": "方法名",
 *   "signature": "static String extractTables(String pdfPath, String outJsonPath)",
 *   "description": "一句话说明",
 *   "params": [{"name","type","required","desc"}],
 *   "returns": [{"name","type","desc"}],
 *   "tasks": ["任务名"],
 *   "variants": ["同类变体的全类名"]
 * }
 * </pre>
 * 改完调 {@link #reload()} 即可生效（自检会重新反射校验）。
 */
public class SkillMethodCatalog {

    private static volatile List<Map<String, Object>> cache;

    /** 全部方法（按文件名排序，文件内按顺序） */
    public static List<Map<String, Object>> all() {
        List<Map<String, Object>> local = cache;
        if (local == null) {
            synchronized (SkillMethodCatalog.class) {
                local = cache;
                if (local == null) {
                    local = load();
                    cache = local;
                }
            }
        }
        return local;
    }

    /** 条目数 */
    public static int count() {
        return all().size();
    }

    /** 重新从磁盘加载 */
    public static synchronized void reload() {
        cache = load();
    }

    private static List<Map<String, Object>> load() {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        File dir = new File(SkillPaths.root(), "catalog");
        File[] files = dir.listFiles();
        if (files == null) {
            return list;
        }
        Arrays.sort(files, new Comparator<File>() {
            public int compare(File a, File b) {
                return a.getName().compareTo(b.getName());
            }
        });
        for (File f : files) {
            if (!f.isFile() || !f.getName().toLowerCase().endsWith(".json")) {
                continue;
            }
            try {
                String text = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
                JSONArray arr = JSON.parseArray(text);
                if (arr == null) {
                    continue;
                }
                for (int i = 0; i < arr.size(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    if (o != null) {
                        list.add(o);
                    }
                }
            } catch (Exception e) {
                // 单个文件坏了不影响其它族
                System.err.println("[SkillMethodCatalog] 解析失败: " + f.getName() + " - " + e.getMessage());
            }
        }
        return list;
    }

    private SkillMethodCatalog() {
    }
}
