<template>
    <div class="warp" id="user_info">
        <el-row class="card">
            <el-col>
                <h1 class="text-center">
                    个人信息
                </h1>
            </el-col>
            <el-col>
                <el-form ref="form" :rules="rules" :model="form" label-width="100px">
                    <el-col :xs="24" :sm="12" :lg="8" class="el_form_item_warp">
                        <el-form-item label="头像">
                            <el-upload class="avatar-uploader" drag accept="image/gif, image/jpeg, image/png, image/jpg"
                                action="" :http-request="uploadAvatar" :show-file-list="false">
                                <img v-if="form.avatar" :src="$fullUrl(form.avatar)" class="avatar">
                                <i v-else class="el-icon-plus avatar-uploader-icon"></i>
                            </el-upload>
                        </el-form-item>
                    </el-col>
                    <el-col :xs="24" :sm="12" :lg="8" class="el_form_item_warp">
                        <el-form-item label="用户名" prop="username">
                            {{obj.username}}
                        </el-form-item>
                    </el-col>
                    <el-col :xs="24" :sm="12" :lg="8" class="el_form_item_warp">
                        <el-form-item prop="nickname" label="昵称">
                            <el-input v-model="form.nickname" :minlength="0" :maxlength="16" placeholder="" />
                        </el-form-item>
                    </el-col>

                    <el-col :xs="24" :sm="12" :lg="8" class="el_form_item_warp">
                        <el-form-item label="用户组" prop="user_group">
                            {{obj.user_group}}
                        </el-form-item>
                    </el-col>

                    <el-col :xs="24" :sm="12" :lg="8" class="el_form_item_warp">
                        <el-form-item prop="phone" label="手机号码">
                            <el-input v-model="form.phone" :minlength="0" :maxlength="11"
                                placeholder="用户的手机号码，用于找回密码时或登录时" />
                        </el-form-item>
                    </el-col>

                    <el-col :xs="24" :sm="12" :lg="8" class="el_form_item_warp">
                        <el-form-item label="状态" prop="state">
                            {{list_user_state.getVal("name",{"value": obj.state})}}
                        </el-form-item>
                    </el-col>

                    <el-col :xs="24" :sm="12" :lg="8" class="el_form_item_warp">
                        <el-form-item prop="email" label="邮箱">
                            <el-input v-model="form.email" :minlength="0" :maxlength="64"
                                placeholder="用户的邮箱，用于找回密码时或登录时" />
                        </el-form-item>
                    </el-col>

                    <el-col :xs="24" :sm="12" :lg="8" class="el_form_btn_warp">
                        <el-form-item>
                            <el-button type="primary" @click="submit()">提交</el-button>
                            <el-button @click="cancel()">取消</el-button>
                            <router-link v-if="source_table && ($check_action(source_table_check_url,'get') || $check_action(source_table_check_url,'set'))" class="el-button float-right el-button--default el-button--primary"
                                         :to="source_table_url">详情
                            </router-link>
                        </el-form-item>
                    </el-col>
                </el-form>
            </el-col>
        </el-row>
    </div>
</template>


<script>
    import mixin from '@/mixins/page.js';

    export default {
        mixins: [mixin],
        components: {},
        data() {
            return {
                // 路径
                url_get_obj: "~/api/user/get_obj?",
                url_set: "~/api/user/set?",
                url_upload: "~/api/user/upload?",
                url_user_group_get_obj: "~/api/user_group/get_obj?",
                source_table: null,
                source_table_name: null,
                source_table_check_url: "",
                source_table_url:"",

                // 字段
                field: "user_id",

                // 查询
                query: {
                    "user_id": this.$store.state.user.user_id
                },

                // 表单
                form: {
                    user_id: this.$store.state.user.user_id,
                    username: "",
                    phone: "",
                    email: "",
                    nickname: "",
                    avatar: ""
                },

                list_user_state: [{
                    value: 1,
                    name: "可用"
                }, {
                    value: 2,
                    name: "异常"
                }, {
                    value: 3,
                    name: "已冻结"
                }, {
                    value: 4,
                    name: "已注销"
                }],

                // 校验规则
                // 修正（2026-08-09）：昵称 max 16 → 20，邮箱/手机改为必填并使用新校验
                rules: {
                    nickname: [{
                            required: true,
                            message: '昵称不能为空！',
                            trigger: 'blur'
                        },
                        // 修正：长度 max 16 → 20
                        // 原代码：{ min: 2, max: 16, message: '长度在 2 到 16 个字符', trigger: 'blur' }
                        {
                            min: 2,
                            max: 20,
                            message: '长度在 2 到 20 个字符',
                            trigger: 'blur'
                        }
                    ],
                    // 修正（2026-08-09）：手机改为必填 + 11 位中国大陆手机号
                    // 原代码：phone: [{ min: 11, max: 11, message: '长度为 11 个字符', trigger: 'blur' }]
                    phone: [{
                            required: true,
                            message: '手机号不能为空！',
                            trigger: 'blur'
                        },
                        {
                            pattern: /^(13[0-9]|14[01456879]|15[0-35-9]|16[2567]|17[0-8]|18[0-9]|19[0-35-9])\d{8}$/,
                            message: '请输入正确的手机号码 例：18955552312!',
                            trigger: 'blur'
                        }
                    ],
                    // 修正（2026-08-09）：邮箱改为必填 + 严格格式
                    email: [{
                            required: true,
                            message: '邮箱不能为空！',
                            trigger: 'blur'
                        },
                        {
                            pattern: /^[a-zA-Z0-9_-]+@[a-zA-Z0-9_-]+(\.[a-zA-Z0-9_-]+)+$/,
                            message: '请输入正确的邮箱地址 例：test@test.com!',
                            trigger: 'blur'
                        }
                    ]
                }
            }
        },
        methods: {
            /**
             * 上传封面图
             * @param {Object} param
             */
            uploadAvatar(param) {
                this.uploadFile(param.file, "avatar");
            },
            /**
             * 提交前校验
             * @param {Object} param
             */
            // 修正（2026-08-09）：昵称 2-12 → 2-20，邮箱/手机改为必填，手机统一为 11 位中国大陆手机号
            submit_check(param) {
                var ret = null;

                var email_regular = /^[a-zA-Z0-9_-]+@[a-zA-Z0-9_-]+(\.[a-zA-Z0-9_-]+)+$/;
                // 修正（2026-08-09）：手机正则使用完整 11 位中国大陆号段
                // 原正则：var phone_regular = /^(13[0-9]|14[5|7]|15[0|1|2|3|4|5|6|7|8|9]|18[0|1|2|3|5|6|7|8|9])\d{8}$/;
                var phone_regular = /^(13[0-9]|14[01456879]|15[0-35-9]|16[2567]|17[0-8]|18[0-9]|19[0-35-9])\d{8}$/;

                var {nickname, email, phone} = param;

                // 修正（2026-08-09）：昵称改为必填，长度 2-12 → 2-20
                // 原代码：if (nickname && nickname.length > 12 || nickname.length < 2) { ret = "昵称长度应为2个字符到12个字符之间"; }
                if (!nickname) {
                    ret = "昵称不能为空！";
                }
                else if (nickname.length > 20 || nickname.length < 2) {
                    ret = "昵称长度应为2个字符到20个字符之间";
                }
                // 修正（2026-08-09）：邮箱改为必填且必须符合格式
                // 原代码：else if (email && !email_regular.test(email)) { ret = "请输入正确的邮箱地址 例：test@test.com!"; }
                else if (!email) {
                    ret = "邮箱不能为空！";
                }
                else if (!email_regular.test(email)) {
                    ret = "请输入正确的邮箱地址 例：test@test.com!";
                }
                // 修正（2026-08-09）：手机改为必填且必须为 11 位中国大陆手机号
                // 原代码：else if (phone && !phone_regular.test(phone)) { ret = "请输入正确的手机号码 例：18955552312!"; }
                else if (!phone) {
                    ret = "手机号不能为空！";
                }
                else if (!phone_regular.test(phone)) {
                    ret = "请输入正确的手机号码 例：18955552312!";
                }
                return ret;
            },
            /**
             * @description 获取用户信息
             * @param {Function} func 回调函数
             */
            async submit_after(json, func){
                this.$get_user(() => {
                    if (this.oauth.signIn) {
                        if (this.user.user_id) {
                            // 执行获取权限并存储
                            this.$get_auth(this.user.user_group)
                            if (func) {
                                func(json);
                            }
                            this.$router.go(-1);
                        } else {
                            this.$router.push({
                                path: "/login"
                            })
                        }
                    } else {
                        if (func) {
                            func(json);
                        }
                        this.$router.go(-1);
                    }
                });
            },
            async get_obj_after(json, func){
                let user_group = this.$store.state.user.user_group;
                var json = await this.$get("~/api/user_group/get_obj?name="+user_group);
                if(json.result && json.result.obj){
                    if (json.result.obj.source_table) {
                        this.source_table = json.result.obj.source_table
                        this.source_table_name = user_group
                        this.source_table_check_url = "/"+this.source_table +"/view";
                        this.source_table_url = this.source_table_check_url+"?user_id=" +this.form.user_id
                    }
                }
            }
        },
        created() {}
    }
</script>


<style>
    #user_info .card {
        padding: 2rem 1rem;
    }

    #user_info .text-center {
        text-align: center;
    }

    #user_info .avatar-uploader .el-upload {
        border: 1px dashed #d9d9d9;
        border-radius: 6px;
        cursor: pointer;
        position: relative;
        overflow: hidden;
    }

    #user_info .avatar-uploader .el-upload:hover {
        border-color: #409EFF;
    }

    #user_info .avatar-uploader-icon {
        font-size: 28px;
        color: #8c939d;
        width: 178px;
        height: 178px;
        line-height: 178px;
        text-align: center;
    }

    #user_info .avatar {
        width: 178px;
        height: 178px;
        display: block;
    }
</style>
