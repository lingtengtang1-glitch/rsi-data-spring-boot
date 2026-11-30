package com.horsecoder.common.whuTalent.core.flow;

import com.horsecoder.common.status.Status;
import com.horsecoder.common.whuTalent.core.flow.codegen.catalog.SkillMethodCatalog;
import com.horsecoder.common.whuTalent.core.flow.task.TaskOrchestration;
import com.horsecoder.common.whuTalent.core.flow.task.TaskRegistry;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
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
