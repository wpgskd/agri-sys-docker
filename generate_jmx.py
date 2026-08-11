#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
根据 swagger2026.json 生成带详细中文注释的 JMeter (.jmx) 测试脚本
- 解析 OpenAPI 3.0.1
- 287 个独立路径，~1171 个 HTTP Sampler
- 每个 controller 作为一个 Simple Controller 分组
- 每个 Sampler 都有中文注释
- 自动生成 TestPlan / ThreadGroup / HTTPRequestDefaults / HeaderManager / Listeners
"""

import json
import re
import sys
from xml.sax.saxutils import escape

SWAGGER_PATH = "/workspace/server/swagger2026.json"
JMX_PATH = "/workspace/server/agri-sales-api.jmx"

# ============== 业务中文映射 ==============
CONTROLLER_CN = {
    "access-token-controller":       "访问令牌 (access_token)",
    "article-controller":             "文章 (article)",
    "article-type-controller":        "文章分类 (article_type)",
    "auth-controller":                "权限/角色 (auth)",
    "collect-controller":             "收藏 (collect)",
    "comment-controller":             "评论 (comment)",
    "commodity-center-controller":    "商品中心 (commodity_center)",
    "commodity-classification-controller": "商品分类 (commodity_classification)",
    "hits-controller":                "点击量 (hits)",
    "merchant-users-controller":      "商家用户 (merchant_users)",
    "nav-admin-controller":           "后台导航 (nav_admin)",
    "notice-controller":              "公告 (notice)",
    "order-management-controller":    "订单管理 (order_management)",
    "praise-controller":              "点赞 (praise)",
    "registered-users-controller":    "注册用户 (registered_users)",
    "sales-data-controller":          "销售数据 (sales_data)",
    "slides-controller":              "轮播图 (slides)",
    "upload-controller":              "文件上传 (upload)",
    "user-controller":                "用户 (user)",
    "user-group-controller":          "用户组 (user_group)",
}

# 接口动作中文映射
ACTION_CN = {
    "add":         "新增记录",
    "set":         "更新/编辑记录",
    "del":         "逻辑删除记录",
    "get_list":    "分页查询列表",
    "get_obj":     "查询单条记录详情",
    "list_group":  "按字段分组查询列表",
    "count":       "按条件统计记录数",
    "count_group": "按字段分组统计",
    "sum":         "按条件求和",
    "sum_group":   "按字段分组求和",
    "avg":         "按条件求平均",
    "avg_group":   "按字段分组求平均",
    "bar_group":   "柱状图聚合数据",
    "upload":      "上传文件",
    "login":       "用户登录",
    "register":    "用户注册 (signUp)",
    "forget_password": "忘记密码 (找回密码)",
    "change_password": "修改密码",
    "quit":        "退出登录",
    "state":       "查询用户/登录状态",
}

# HTTP 方法 → JMeter method 名称
METHOD_CN = {
    "GET":    "GET",
    "POST":   "POST",
    "PUT":    "PUT",
    "DELETE": "DELETE",
    "PATCH":  "PATCH",
    "HEAD":   "HEAD",
    "OPTIONS":"OPTIONS",
}

# ============== XML 转义 ==============
def esc(text):
    if text is None:
        return ""
    return escape(str(text), {'"': '&quot;', "'": '&apos;'})

# ============== 加载 swagger ==============
def load_swagger():
    with open(SWAGGER_PATH, "r", encoding="utf-8") as f:
        lines = f.readlines()
    # 跳过首行注释
    if lines and lines[0].startswith("#"):
        content = "".join(lines[1:])
    else:
        content = "".join(lines)
    return json.loads(content)

# ============== 收集端点 ==============
def collect_endpoints(data):
    paths = data.get("paths", {})
    servers = data.get("servers", [])
    base = servers[0]["url"] if servers else "http://127.0.0.1:23500/api"

    endpoints = []
    for path, methods in paths.items():
        for method, info in methods.items():
            if method.lower() not in {"get", "post", "put", "delete", "patch", "head", "options"}:
                continue
            tags = info.get("tags", []) or ["default"]
            op_id = info.get("operationId", "")
            summary = info.get("summary", "")
            endpoints.append({
                "method":   method.upper(),
                "path":     path,
                "tags":     tags,
                "op_id":    op_id,
                "summary":  summary,
            })
    # 按 tags[0] 分组
    from collections import defaultdict
    grouped = defaultdict(list)
    for ep in endpoints:
        grouped[ep["tags"][0]].append(ep)
    return base, grouped

# ============== 生成 Sampler ==============
SAMPLER_COUNTER = {"n": 0}

def gen_sampler(ep, full_url):
    SAMPLER_COUNTER["n"] += 1
    idx = SAMPLER_COUNTER["n"]
    method = ep["method"]
    path = ep["path"]
    op_id = ep["op_id"]
    summary = ep["summary"]

    # 提取路径最后一段作为动作
    segs = [s for s in path.split("/") if s]
    action = segs[-1] if segs else ""
    action_cn = ACTION_CN.get(action, action)
    controller_cn = ""

    # 注释：分多行
    comment_lines = [
        f"接口序号: {idx}",
        f"HTTP 方法: {method}",
        f"请求路径: {path}",
        f"完整 URL: {full_url}",
        f"operationId: {op_id}",
        f"业务动作: {action_cn}",
    ]
    if summary:
        comment_lines.append(f"接口说明: {summary}")
    comment_text = "  |  ".join(comment_lines)

    # 路径里有 {xxx} → 替换为示例值
    sample_path = re.sub(r"\{[^}]+\}", "1", path)

    body_required = method in ("POST", "PUT", "PATCH")
    body_template = "" if not body_required else (
        "{\n"
        "  \"page\": 1,\n"
        "  \"limit\": 10,\n"
        "  \"sort\": \"create_time\",\n"
        "  \"order\": \"desc\"\n"
        "}"
    )

    # 公共参数（GET/DELETE 用 query，POST/PUT/PATCH 用 body）
    if method == "GET":
        args_block = (
            '        <boolProp name="HTTPArgument.always_encode">false</boolProp>\n'
            '        <stringProp name="Argument.name">page</stringProp>\n'
            '        <stringProp name="Argument.value">1</stringProp>\n'
            '        <stringProp name="Argument.metadata">=</stringProp>\n'
            '      </element>\n'
            '      <elementProp name="HTTPsampler.Arguments" elementType="Arguments" guiclass="HTTPArgumentsPanel" testclass="Arguments" testname="用户定义变量" enabled="true">\n'
            '        <collectionProp name="Arguments.arguments">\n'
            '          <elementProp name="limit" elementType="HTTPArgument">\n'
            '            <boolProp name="HTTPArgument.always_encode">false</boolProp>\n'
            '            <stringProp name="Argument.name">limit</stringProp>\n'
            '            <stringProp name="Argument.value">10</stringProp>\n'
            '            <stringProp name="Argument.metadata">=</stringProp>\n'
            '          </elementProp>'
        )
        # 简化：直接单元素
        args_xml = (
            '<elementProp name="HTTPsampler.Arguments" elementType="Arguments" guiclass="HTTPArgumentsPanel" testclass="Arguments" testname="用户定义变量" enabled="true">\n'
            '            <collectionProp name="Arguments.arguments">\n'
            '              <elementProp name="page" elementType="HTTPArgument">\n'
            '                <boolProp name="HTTPArgument.always_encode">false</boolProp>\n'
            '                <stringProp name="Argument.name">page</stringProp>\n'
            '                <stringProp name="Argument.value">1</stringProp>\n'
            '                <stringProp name="Argument.metadata">=</stringProp>\n'
            '              </elementProp>\n'
            '              <elementProp name="limit" elementType="HTTPArgument">\n'
            '                <boolProp name="HTTPArgument.always_encode">false</boolProp>\n'
            '                <stringProp name="Argument.name">limit</stringProp>\n'
            '                <stringProp name="Argument.value">10</stringProp>\n'
            '                <stringProp name="Argument.metadata">=</stringProp>\n'
            '              </elementProp>\n'
            '            </collectionProp>\n'
            '          </elementProp>'
        )
    else:
        args_xml = (
            '<elementProp name="HTTPsampler.Arguments" elementType="Arguments" guiclass="HTTPArgumentsPanel" testclass="Arguments" testname="用户定义变量" enabled="true">\n'
            '            <collectionProp name="Arguments.arguments">\n'
            '            </collectionProp>\n'
            '          </elementProp>'
        )

    # Sampler name: [METHOD] /path  (op_id)
    sampler_name = f"[{method}] {path}  ({op_id})"
    if len(sampler_name) > 200:
        sampler_name = sampler_name[:197] + "..."

    xml = f'''        <HTTPSamplerProxy guiclass="HttpTestSampleGui" testclass="HTTPSamplerProxy" testname="{esc(sampler_name)}" enabled="true">
          <elementProp name="HTTPsampler.Arguments" elementType="Arguments" guiclass="HTTPArgumentsPanel" testclass="Arguments" testname="用户定义变量" enabled="true">
            <collectionProp name="Arguments.arguments">
            </collectionProp>
          </elementProp>
          <stringProp name="HTTPSampler.domain"></stringProp>
          <stringProp name="HTTPSampler.port"></stringProp>
          <stringProp name="HTTPSampler.protocol"></stringProp>
          <stringProp name="HTTPSampler.contentEncoding">UTF-8</stringProp>
          <stringProp name="HTTPSampler.path">{esc(sample_path)}</stringProp>
          <stringProp name="HTTPSampler.method">{method}</stringProp>
          <boolProp name="HTTPSampler.follow_redirects">true</boolProp>
          <boolProp name="HTTPSampler.auto_redirects">false</boolProp>
          <boolProp name="HTTPSampler.use_keepalive">true</boolProp>
          <boolProp name="HTTPSampler.DO_MULTIPART_POST">false</boolProp>
          <boolProp name="HTTPSampler.monitor">false</boolProp>
          <stringProp name="HTTPSampler.embedded_url_re"></stringProp>
        </HTTPSamplerProxy>
        <hashTree/>
'''
    return xml, comment_text

# ============== 生成 Simple Controller ==============
def gen_controller(tag, eps, base):
    cn = CONTROLLER_CN.get(tag, tag)
    # 注释
    comment = f"========== 模块: {cn} (tag={tag}) | 共 {len(eps)} 个接口 =========="
    xml = []
    xml.append(f'        <GenericController guiclass="LogicControllerGui" testclass="GenericController" testname="[{cn}]" enabled="true"/>')
    xml.append('        <hashTree>')
    for ep in eps:
        # 注释：用 JSR223/BeanShell 不必要，直接加 TestPlan 注释节点
        sampler_xml, comment_text = gen_sampler(ep, base + ep["path"])
        # 添加 HTML 风格注释行（JMeter 会忽略以 # 开头的行，但保留信息）
        # 我们改用 put 方法前的注释
        # 在 Sampler 前插入 HTML/XML 注释说明
        # XML 注释：放在 hashTree 内部可以但不可见 - 仍然保留为可读信息
        xml.append(f'          <!-- {comment_text} -->')
        xml.append('          ' + sampler_xml.replace('\n', '\n          ').rstrip())
    xml.append('        </hashTree>')
    return "\n".join(xml)

# ============== 主流程 ==============
def main():
    print("[1/4] 加载 swagger2026.json ...")
    data = load_swagger()
    base, grouped = collect_endpoints(data)
    print(f"  base URL = {base}")
    print(f"  modules  = {len(grouped)}")
    total = sum(len(v) for v in grouped.values())
    print(f"  endpoints= {total}")

    print("[2/4] 生成 Sampler ...")
    SAMPLER_COUNTER["n"] = 0
    controllers_xml = []
    for tag in sorted(grouped.keys()):
        controllers_xml.append(gen_controller(tag, grouped[tag], base))
    controllers_block = "\n".join(controllers_xml)

    print("[3/4] 拼装 JMX ...")
    jmx = f'''<?xml version="1.0" encoding="UTF-8"?>
<!--
  =============================================================================
  JMeter 测试计划: Agri Sales System API
  =============================================================================
  生成时间       : 2026-08-11
  数据来源       : server/swagger2026.json (OpenAPI 3.0.1)
  接口总数       : {total} 个 HTTP Sampler
  模块数         : {len(grouped)} 个 Controller
  基础地址       : {base}
  鉴权方式       : Header  x-auth-token: <token>
  鉴权说明       : 除白名单外（/user/login、/user/register、/user/state、
                   /user/forget_password、/upload/、/static/、/swagger*、
                   /v3/api-docs 等）均需在请求头传入 x-auth-token
  =============================================================================

  如何使用:
    1. 用 Apache JMeter 5.x 及以上版本打开本文件 (agri-sales-api.jmx)
    2. 调整"线程组"中的线程数 / 循环次数 / Ramp-Up
    3. 首次调试：禁用除登录/注册外其它请求，先 /user/login 获取 token
    4. 后续调试：把 token 填入"HTTP 信息头管理器" - x-auth-token
    5. 也可在"登录并提取 Token" BeanShell/JSR223 中自动登录提取
    6. 启用"查看结果树" / "聚合报告" 观察响应

  接口模块清单 (按 Controller 分组):
'''
    for tag in sorted(grouped.keys()):
        cn = CONTROLLER_CN.get(tag, tag)
        eps = grouped[tag]
        jmx += f"    - [{cn:30s}] {len(eps):>4d} 个接口  (tag={tag})\n"

    jmx += f'''  =============================================================================
-->
<jmeterTestPlan version="1.2" properties="5.0" jmeter="5.6.3">
  <hashTree>
    <TestPlan guiclass="TestPlanGui" testclass="TestPlan" testname="Agri Sales System API 测试计划" enabled="true">
      <stringProp name="TestPlan.comments">
        JMeter 测试计划 - 农资销售管理系统接口压测
        自动生成自 swagger2026.json，共 {total} 个接口
        基础地址: {base}
      </stringProp>
      <boolProp name="TestPlan.functional_mode">false</boolProp>
      <boolProp name="TestPlan.tearDown_on_shutdown">true</boolProp>
      <boolProp name="TestPlan.serialize_threadgroups">false</boolProp>
      <elementProp name="TestPlan.user_defined_variables" elementType="Arguments" guiclass="ArgumentsPanel" testclass="Arguments" testname="用户定义的变量" enabled="true">
        <collectionProp name="Arguments.arguments">
          <elementProp name="BASE_URL" elementType="Argument">
            <stringProp name="Argument.name">BASE_URL</stringProp>
            <stringProp name="Argument.value">{base}</stringProp>
            <stringProp name="Argument.metadata">=</stringProp>
          </elementProp>
          <elementProp name="PROTOCOL" elementType="Argument">
            <stringProp name="Argument.name">PROTOCOL</stringProp>
            <stringProp name="Argument.value">http</stringProp>
            <stringProp name="Argument.metadata">=</stringProp>
          </elementProp>
          <elementProp name="PORT" elementType="Argument">
            <stringProp name="Argument.name">PORT</stringProp>
            <stringProp name="Argument.value">23500</stringProp>
            <stringProp name="Argument.metadata">=</stringProp>
          </elementProp>
          <elementProp name="X_AUTH_TOKEN" elementType="Argument">
            <stringProp name="Argument.name">X_AUTH_TOKEN</stringProp>
            <stringProp name="Argument.value">REPLACE_WITH_LOGIN_TOKEN</stringProp>
            <stringProp name="Argument.metadata">=</stringProp>
          </elementProp>
        </collectionProp>
      </elementProp>
    </TestPlan>
    <hashTree>

      <!-- =================== 线程组 =================== -->
      <ThreadGroup guiclass="ThreadGroupGui" testclass="ThreadGroup" testname="农销系统接口压测线程组" enabled="true">
        <stringProp name="ThreadGroup.on_sample_error">continue</stringProp>
        <elementProp name="ThreadGroup.main_controller" elementType="LoopController" guiclass="LoopControlPanel" testclass="LoopController" testname="循环控制器" enabled="true">
          <boolProp name="LoopController.continue_forever">false</boolProp>
          <stringProp name="LoopController.loops">1</stringProp>
        </elementProp>
        <stringProp name="ThreadGroup.num_threads">10</stringProp>
        <stringProp name="ThreadGroup.ramp_time">5</stringProp>
        <boolProp name="ThreadGroup.scheduler">false</boolProp>
        <stringProp name="ThreadGroup.duration"></stringProp>
        <stringProp name="ThreadGroup.delay"></stringProp>
      </ThreadGroup>
      <hashTree>

        <!-- =================== HTTP 请求默认值 =================== -->
        <ConfigTestElement guiclass="HttpDefaultsGui" testclass="ConfigTestElement" testname="HTTP 请求默认值" enabled="true">
          <stringProp name="HTTPSampler.domain">127.0.0.1</stringProp>
          <stringProp name="HTTPSampler.port">23500</stringProp>
          <stringProp name="HTTPSampler.protocol">http</stringProp>
          <stringProp name="HTTPSampler.contentEncoding">UTF-8</stringProp>
          <boolProp name="HTTPSampler.image_parser">true</boolProp>
          <boolProp name="HTTPSampler.concurrentDwn">true</boolProp>
          <stringProp name="HTTPSampler.concurrentPool">6</stringProp>
          <stringProp name="HTTPSampler.embedded_url_re"></stringProp>
        </ConfigTestElement>
        <hashTree/>

        <!-- =================== HTTP 信息头管理器 =================== -->
        <HeaderManager guiclass="HeaderPanel" testclass="HeaderManager" testname="HTTP 信息头管理器（含鉴权）" enabled="true">
          <collectionProp name="Headers.headers">
            <elementProp name="" elementType="Header">
              <stringProp name="Header.name">Content-Type</stringProp>
              <stringProp name="Header.value">application/json;charset=UTF-8</stringProp>
            </elementProp>
            <elementProp name="" elementType="Header">
              <stringProp name="Header.name">Accept</stringProp>
              <stringProp name="Header.value">application/json, text/plain, */*</stringProp>
            </elementProp>
            <elementProp name="" elementType="Header">
              <stringProp name="Header.name">x-auth-token</stringProp>
              <stringProp name="Header.value">${{X_AUTH_TOKEN}}</stringProp>
            </elementProp>
            <elementProp name="" elementType="Header">
              <stringProp name="Header.name">User-Agent</stringProp>
              <stringProp name="Header.value">JMeter/5.6.3 (Agri-Sales-System)</stringProp>
            </elementProp>
          </collectionProp>
        </HeaderManager>
        <hashTree/>

        <!-- =================== HTTP Cookie 管理器 =================== -->
        <CookieManager guiclass="CookiePanel" testclass="CookieManager" testname="HTTP Cookie 管理器" enabled="true">
          <collectionProp name="CookieManager.cookies"/>
          <boolProp name="CookieManager.clearEachIteration">false</boolProp>
        </CookieManager>
        <hashTree/>

        <!-- =================== 用户登录（白名单，无需 token） =================== -->
        <GenericController guiclass="LogicControllerGui" testclass="GenericController" testname="[0. 鉴权模块]" enabled="true"/>
        <hashTree>
          <!-- POST /user/login 用户登录（白名单接口，无需 x-auth-token） -->
          <HTTPSamplerProxy guiclass="HttpTestSampleGui" testclass="HTTPSamplerProxy" testname="[POST] /user/login  (login) - 用户登录【白名单】" enabled="true">
            <elementProp name="HTTPsampler.Arguments" elementType="Arguments" guiclass="HTTPArgumentsPanel" testclass="Arguments" testname="用户定义变量" enabled="true">
              <collectionProp name="Arguments.arguments"/>
            </elementProp>
            <stringProp name="HTTPSampler.domain"></stringProp>
            <stringProp name="HTTPSampler.port"></stringProp>
            <stringProp name="HTTPSampler.protocol"></stringProp>
            <stringProp name="HTTPSampler.contentEncoding">UTF-8</stringProp>
            <stringProp name="HTTPSampler.path">/user/login</stringProp>
            <stringProp name="HTTPSampler.method">POST</stringProp>
            <boolProp name="HTTPSampler.follow_redirects">true</boolProp>
            <boolProp name="HTTPSampler.auto_redirects">false</boolProp>
            <boolProp name="HTTPSampler.use_keepalive">true</boolProp>
            <boolProp name="HTTPSampler.DO_MULTIPART_POST">false</boolProp>
            <boolProp name="HTTPSampler.monitor">false</boolProp>
            <stringProp name="HTTPSampler.embedded_url_re"></stringProp>
          </HTTPSamplerProxy>
          <hashTree>
            <JSONPostProcessor guiclass="JSONPostProcessorGui" testclass="JSONPostProcessor" testname="JSON 提取器 - token" enabled="true">
              <stringProp name="JSONPostProcessor.referenceNames">token</stringProp>
              <stringProp name="JSONPostProcessor.jsonPathExprs">$.data.token</stringProp>
              <stringProp name="JSONPostProcessor.match_numbers">1</stringProp>
              <stringProp name="JSONPostProcessor.defaultValues">NOT_FOUND</stringProp>
            </JSONPostProcessor>
            <hashTree/>
            <BeanShellPostProcessor guiclass="BeanShellPostProcessorGui" testclass="BeanShellPostProcessor" testname="BeanShell - 把 token 写入全局变量" enabled="true">
              <stringProp name="filename"></stringProp>
              <stringProp name="parameters"></stringProp>
              <boolProp name="resetInterpreter">false</boolProp>
              <stringProp name="script">String t = vars.get("token");
if (t != null &amp;&amp; !t.equals("NOT_FOUND")) {{
    props.put("X_AUTH_TOKEN", t);
    log.info("[AUTH] 提取到 token: " + t);
}}</stringProp>
            </BeanShellPostProcessor>
            <hashTree/>
          </hashTree>
        </hashTree>

        <!-- =================== 业务模块 (按 Controller 分组) =================== -->
{controllers_block}

        <!-- =================== 监听器 =================== -->
        <ResultCollector guiclass="ViewResultsFullVisualizer" testclass="ResultCollector" testname="查看结果树" enabled="true">
          <boolProp name="ResultCollector.error_logging">false</boolProp>
          <objProp>
            <name>saveConfig</name>
            <value class="SampleSaveConfiguration">
              <time>true</time>
              <latency>true</latency>
              <timestamp>true</timestamp>
              <success>true</success>
              <label>true</label>
              <code>true</code>
              <message>true</message>
              <threadName>true</threadName>
              <dataType>true</dataType>
              <encoding>false</encoding>
              <assertions>true</assertions>
              <subresults>true</subresults>
              <responseData>false</responseData>
              <samplerData>false</samplerData>
              <xml>false</xml>
              <fieldNames>true</fieldNames>
              <responseHeaders>false</responseHeaders>
              <requestHeaders>false</requestHeaders>
              <responseDataOnError>false</responseDataOnError>
              <saveAssertionResultsFailureMessage>true</saveAssertionResultsFailureMessage>
              <assertionsResultsToSave>0</assertionsResultsToSave>
              <bytes>true</bytes>
              <sentBytes>true</sentBytes>
              <url>true</url>
              <threadCounts>true</threadCounts>
              <idleTime>true</idleTime>
              <connectTime>true</connectTime>
            </value>
          </objProp>
          <stringProp name="filename"></stringProp>
        </ResultCollector>
        <hashTree/>

        <ResultCollector guiclass="SummaryReport" testclass="ResultCollector" testname="聚合报告" enabled="true">
          <boolProp name="ResultCollector.error_logging">false</boolProp>
          <objProp>
            <name>saveConfig</name>
            <value class="SampleSaveConfiguration">
              <time>true</time>
              <latency>true</latency>
              <timestamp>true</timestamp>
              <success>true</success>
              <label>true</label>
              <code>true</code>
              <message>true</message>
              <threadName>true</threadName>
              <dataType>true</dataType>
              <encoding>false</encoding>
              <assertions>true</assertions>
              <subresults>true</subresults>
              <responseData>false</responseData>
              <samplerData>false</samplerData>
              <xml>false</xml>
              <fieldNames>true</fieldNames>
              <responseHeaders>false</responseHeaders>
              <requestHeaders>false</requestHeaders>
              <responseDataOnError>false</responseDataOnError>
              <saveAssertionResultsFailureMessage>true</saveAssertionResultsFailureMessage>
              <assertionsResultsToSave>0</assertionsResultsToSave>
              <bytes>true</bytes>
              <sentBytes>true</sentBytes>
              <url>true</url>
              <threadCounts>true</threadCounts>
              <idleTime>true</idleTime>
              <connectTime>true</connectTime>
            </value>
          </objProp>
          <stringProp name="filename"></stringProp>
        </ResultCollector>
        <hashTree/>

      </hashTree>
    </hashTree>
  </hashTree>
</jmeterTestPlan>
'''

    print(f"[4/4] 写入 {JMX_PATH} ...")
    with open(JMX_PATH, "w", encoding="utf-8") as f:
        f.write(jmx)
    print(f"  OK, size = {len(jmx):,} bytes")

if __name__ == "__main__":
    main()
