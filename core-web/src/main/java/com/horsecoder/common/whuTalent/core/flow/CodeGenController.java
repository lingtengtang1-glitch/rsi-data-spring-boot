package com.horsecoder.common.whuTalent.core.flow;

import com.horsecoder.common.status.Status;
import com.horsecoder.common.whuTalent.core.flow.codegen.GeneratedTask;
import com.horsecoder.common.whuTalent.core.flow.codegen.JavaTaskGenerator;
import com.horsecoder.common.whuTalent.core.flow.codegen.catalog.SkillMethodCatalog;
import com.horsecoder.common.whuTalent.core.flow.llm.LlmClient;
import com.horsecoder.common.whuTalent.core.flow.llm.LlmProperties;
import com.horsecoder.common.whuTalent.core.flow.llm.PromptBuilder;
import com.horsecoder.common.whuTalent.core.flow.task.TaskOrchestration;
import com.horsecoder.common.whuTalent.core.flow.task.TaskRegistry;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 代码生成相关接口。
 */
@Api(value = "codegen", tags = "代码生成")
@RestController
@RequestMapping("api/engine/codegen")
public class CodeGenController {

    @Autowired
    private TaskRegistry taskRegistry;

    @Autowired
    private PromptBuilder promptBuilder;

    @Autowired
    private JavaTaskGenerator taskGenerator;

    @Autowired
    private LlmClient llmClient;

    @Autowired
    private LlmProperties llmProperties;

    @ApiOperation(value = "模型连通性测试", notes = "发一条极短消息，验证 key 与地址可用")
    @RequestMapping(value = "llm/ping", method = RequestMethod.GET)
    @ResponseBody
    public Map<String, Object> ping() {
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("baseUrl", llmProperties.getBaseUrl());
        data.put("protocol", llmProperties.getProtocol());
        data.put("model", llmProperties.getModel());
        data.put("hasApiKey", llmProperties.hasApiKey());
        long start = System.currentTimeMillis();
        try {
            String reply = llmClient.ping();
            data.put("ok", true);
            data.put("reply", reply);
        } catch (Exception e) {
            data.put("ok", false);
            data.put("error", e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        data.put("elapsedMs", System.currentTimeMillis() - start);
        return Status.successBuilder().addDataValue(data).map();
    }

    @ApiOperation(value = "按需求生成编排", notes = "调模型生成 Java 源码 → 编译 → 注册为可运行任务")
    @RequestMapping(value = "generate", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, Object> generate(@RequestParam("requirement") String requirement) {
        GeneratedTask task = taskGenerator.generate(requirement);
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("ok", task.isOk());
        data.put("taskName", task.getTaskName());
        data.put("className", task.getClassName());
        data.put("compileOk", task.isCompileOk());
        data.put("registered", task.isRegistered());
        data.put("sourceLength", task.getSourceLength());
        data.put("sourcePath", task.getSourcePath());
        data.put("promptPath", task.getPromptPath());
        data.put("diagnostics", task.getDiagnostics());
        data.put("compileMs", task.getCompileMs());
        data.put("elapsedMs", task.getElapsedMs());
        data.put("error", task.getError());
        return Status.successBuilder().addDataValue(data).map();
    }

    @ApiOperation(value = "预览提示词", notes = "给定需求，返回将要发给大模型的完整提示词（不调用模型）")
    @RequestMapping(value = "prompt", method = RequestMethod.GET)
    @ResponseBody
    public Map<String, Object> prompt(@RequestParam("q") String requirement,
                                      @RequestParam(value = "className", defaultValue = "AutoTaskPreview") String className,
                                      @RequestParam(value = "taskName", defaultValue = "auto-preview") String taskName) {
        PromptBuilder.Prompt p = promptBuilder.build(requirement, className, taskName);
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("requirement", requirement);
        data.put("className", className);
        data.put("taskName", taskName);
        data.put("systemLength", p.getSystem().length());
        data.put("userLength", p.getUser().length());
        data.put("totalLength", p.length());
        data.put("patternCount", p.getPatternCount());
        data.put("antiPatternCount", p.getAntiPatternCount());
        data.put("system", p.getSystem());
        data.put("user", p.getUser());
        return Status.successBuilder().addDataValue(data).map();
    }

    @ApiOperation(value = "可调用方法清单", notes = "大模型据此选择技能并生成编排代码")
    @RequestMapping(value = "catalog", method = RequestMethod.GET)
    @ResponseBody
    public Map<String, Object> catalog() {
        List<Map<String, Object>> all = SkillMethodCatalog.all();
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("count", all.size());
        data.put("methods", all);
        return Status.successBuilder().addDataValue(data).map();
    }

    @ApiOperation(value = "已生成的动态任务", notes = "运行期注册的任务（大模型生成的编排）")
    @RequestMapping(value = "generated", method = RequestMethod.GET)
    @ResponseBody
    public Map<String, Object> generated() {
        List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
        for (TaskOrchestration t : taskRegistry.all()) {
            if (!taskRegistry.isDynamic(t.name())) {
                continue;
            }
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("name", t.name());
            m.put("title", t.title());
            items.add(m);
        }
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("count", items.size());
        data.put("tasks", items);
        return Status.successBuilder().addDataValue(data).map();
    }
}
