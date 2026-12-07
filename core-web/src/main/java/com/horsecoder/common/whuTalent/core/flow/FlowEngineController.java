package com.horsecoder.common.whuTalent.core.flow;

import cc.eamon.open.flow.remote.FlowRequest;
import com.horsecoder.common.status.Status;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import java.lang.Exception;
import java.lang.Object;
import java.lang.String;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Author: horsecoder
 * Email: eamon@horsecoder.com
 */
@Api(
    value = "flow",
    tags = "流程入口"
)
@RestController
@RequestMapping("api/engine/flow")
public class FlowEngineController {
  /** 运行任意结构的入口流程 */
  private static final String FLOW_RUN_ID = "@com.horsecoder.common.whuTalent.skillTesting.core/FLOW_RUN";

  @Autowired
  private FlowEngineService flowEngineService;

  @ApiOperation(
      value = "默认流程入口",
      notes = "默认流程入口"
  )
  @RequestMapping(
      value = "",
      method = RequestMethod.POST
  )
  @Transactional(
      rollbackFor = Exception.class
  )
  @ResponseBody
  public Map<String, Object> flowEntrance(@RequestBody FlowRequest request) throws Exception {
    return Status.successBuilder()
        .addDataValue(flowEngineService.runFlowByFlowId(request))
        .map();
  }

  @ApiOperation(
      value = "按结构运行流程",
      notes = "直接把整份流程 JSON 作为请求体提交，运行参数取 JSON 中的 samples"
  )
  @RequestMapping(
      value = "/json",
      method = RequestMethod.POST
  )
  @Transactional(
      rollbackFor = Exception.class
  )
  @ResponseBody
  public Map<String, Object> flowJsonEntrance(@RequestBody String structure) throws Exception {
    FlowRequest request = new FlowRequest();
    request.setFlowId(FLOW_RUN_ID);
    Map<String, Object> params = new HashMap<String, Object>();
    params.put("structure", structure);
    request.setParams(params);
    return Status.successBuilder()
        .addDataValue(flowEngineService.runFlowByFlowId(request))
        .map();
  }
}
