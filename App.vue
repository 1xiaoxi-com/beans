<script>
	import { isLoggedIn, ensureLogin, goLogin } from '@/utils/auth.js'

	// 首次启动由入口页 pages/login/login 完成登录；这里只处理从后台切回前台
	let launched = false

	export default {
		onLaunch: function() {
			console.log('App Launch')
		},
		onShow: function() {
			console.log('App Show')
			if (!launched) {
				launched = true
				return
			}
			// 后台停留过久或账号被停用：令牌失效时 401 处理会带回登录页
			if (isLoggedIn()) ensureLogin().catch(() => {})
			else goLogin()
		},
		onHide: function() {
			console.log('App Hide')
		}
	}
</script>

<style lang="scss">
	/*每个页面公共css */
	@import '@/uni_modules/uni-scss/index.scss';
	/* #ifndef APP-NVUE */
	// 设置整个项目的背景色
	page {
		background-color: #F4F6FA;
	}

	/* #endif */
</style>
