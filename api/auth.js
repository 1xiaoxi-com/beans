// 登录与个人资料接口（后端 /app/auth/**）

import { request, upload } from '@/utils/request.js'

/**
 * 微信一键登录：wx.login 拿到的 code 换取登录令牌，首次登录自动注册
 * @param {string} code
 * @returns {Promise<{token:string, expiresIn:number, member:Object}>}
 */
export function loginByCode(code, source, scene) {
	return request({ url: '/app/auth/login', method: 'POST', data: { code, source, scene } })
}

/** 当前用户资料 { memberId, nickname, avatar, phoneBound, phone(脱敏) } */
export function getProfile(showErr = true) {
	return request({ url: '/app/auth/profile', method: 'GET', showErr })
}

/** 绑定手机号：getPhoneNumber 按钮回调里的 code */
export function bindPhone(code) {
	return request({ url: '/app/auth/phone', method: 'POST', data: { code } })
}

/** 修改昵称 */
export function updateNickname(nickname) {
	return request({ url: '/app/auth/profile', method: 'PUT', data: { nickname } })
}

/** 上传头像：chooseAvatar 返回的临时文件路径 */
export function uploadAvatar(filePath) {
	return upload({ url: '/app/auth/avatar', filePath })
}

/** 退出登录（失败不提示，本地照常清除） */
export function logout() {
	return request({ url: '/app/auth/logout', method: 'POST', showErr: false })
}
