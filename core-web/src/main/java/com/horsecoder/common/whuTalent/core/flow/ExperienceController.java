package com.horsecoder.common.whuTalent.core.flow;

import com.horsecoder.common.status.Status;
import com.horsecoder.common.whuTalent.core.flow.experience.AntiPatternCard;
import com.horsecoder.common.whuTalent.core.flow.experience.ExperienceCard;
import com.horsecoder.common.whuTalent.core.flow.experience.ExperienceRetriever;
import com.horsecoder.common.whuTalent.core.flow.experience.ExperienceStore;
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
 * 经验库接口：查看、按需求匹配、热加载。
 */
@Api(value = "experience", tags = "人工编排经验库")
@RestController
@RequestMapping("api/engine/experience")
public class ExperienceController {

    @Autowired
    private ExperienceStore store;

    @Autowired
    private ExperienceRetriever retriever;

    @ApiOperation(value = "经验库概览", notes = "规则 + 正例 + 反例")
    @RequestMapping(value = "list", method = RequestMethod.GET)
    @ResponseBody
    public Map<String, Object> list() {
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("patternCount", store.getPatterns().size());
        data.put("antiPatternCount", store.getAntiPatterns().size());
        data.put("rulesLength", store.getRules().length());
        data.put("lastError", store.getLastError());

        List<Map<String, Object>> patterns = new ArrayList<Map<String, Object>>();
        for (ExperienceCard c : store.getPatterns()) {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", c.getId());
            m.put("title", c.getTitle());
            m.put("stepCount", c.getSteps().size());
            m.put("steps", stepIds(c));
            m.put("pitfallCount", c.getPitfalls().size());
            patterns.add(m);
        }
        data.put("patterns", patterns);

        List<Map<String, Object>> antis = new ArrayList<Map<String, Object>>();
        for (AntiPatternCard c : store.getAntiPatterns()) {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", c.getId());
            m.put("category", c.getFindingCategory());
            m.put("title", c.getTitle());
            m.put("causeCount", c.getCauses().size());
            antis.add(m);
        }
        data.put("antiPatterns", antis);
        return Status.successBuilder().addDataValue(data).map();
    }

    @ApiOperation(value = "按需求匹配经验", notes = "返回命中的正例与反例（含分数）")
    @RequestMapping(value = "match", method = RequestMethod.GET)
    @ResponseBody
    public Map<String, Object> match(@RequestParam("q") String requirement,
                                     @RequestParam(value = "k", defaultValue = "2") int k) {
        List<Map<String, Object>> patterns = new ArrayList<Map<String, Object>>();
        for (ExperienceCard c : retriever.topPatterns(requirement, k)) {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", c.getId());
            m.put("title", c.getTitle());
            m.put("score", retriever.scorePattern(c, requirement.toLowerCase()));
            m.put("steps", stepIds(c));
            patterns.add(m);
        }

        List<Map<String, Object>> antis = new ArrayList<Map<String, Object>>();
        for (AntiPatternCard c : retriever.topAntiPatterns(requirement, k)) {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", c.getId());
            m.put("category", c.getFindingCategory());
            m.put("title", c.getTitle());
            m.put("score", retriever.scoreAnti(c, requirement.toLowerCase()));
            antis.add(m);
        }

        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("requirement", requirement);
        data.put("patterns", patterns);
        data.put("antiPatterns", antis);
        return Status.successBuilder().addDataValue(data).map();
    }

    @ApiOperation(value = "热加载经验库", notes = "改完 json 不用重启")
    @RequestMapping(value = "reload", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, Object> reload() {
        store.reload();
        return list();
    }

    private static List<String> stepIds(ExperienceCard c) {
        List<String> ids = new ArrayList<String>();
        for (ExperienceCard.Step s : c.getSteps()) {
            ids.add(s.getOp());
        }
        return ids;
    }
}
