// 修正（2026-08-09）：API baseURL 改为相对路径
// 原代码：let host_config = "http://127.0.0.1:5000/";
// 报错：GET http://127.0.0.1:5000/api/user/count net::ERR_CONNECTION_REFUSED
// 原因：浏览器去连"自己电脑的 5000 端口"，而不是服务器
// 修复：改为 "/"（相对路径），让请求走当前页面 host
//      → https://192.168.33.61:30443/api/...
//      → 被 nginx gateway 反代到 agri-server:23500
let host_config = "/";
export default host_config;