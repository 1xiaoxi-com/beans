<template>
	<view class="page">
		<!-- 用户卡；本小程序没有游客态，未登录只会在跳转登录页的瞬间出现 -->
		<view class="user" v-if="!member">
			<image class="hero-bg" src="/static/img/card-bg.jpg" mode="aspectFill"></image>
			<view class="user-avatar">
				<uni-icons type="person-filled" size="44" color="#fff"></uni-icons>
			</view>
			<view class="user-info">
				<text class="user-name">正在登录</text>
				<text class="user-tip">登录后可查看你的积分与消费记录</text>
			</view>
			<button class="login-btn" @tap="goLogin">立即登录</button>
		</view>
		<view class="user" v-else>
			<image class="hero-bg" src="/static/img/card-bg.jpg" mode="aspectFill"></image>
			<!-- 微信头像：点击选择或使用微信头像 -->
			<button class="user-avatar avatar-btn" open-type="chooseAvatar" @chooseavatar="onChooseAvatar">
				<image v-if="avatarUrl" class="avatar-img" :src="avatarUrl" mode="aspectFill"></image>
				<uni-icons v-else type="person-filled" size="44" color="#fff"></uni-icons>
				<view class="avatar-edit">
					<uni-icons type="camera-filled" size="12" color="#007AFF"></uni-icons>
				</view>
			</button>
			<view class="user-info">
				<view class="name-line">
					<!-- 占位文字的颜色用 placeholder-style：页面样式是 scoped 的，placeholder-class 匹配不到 -->
					<input class="user-name nickname-input" type="nickname" :value="member.nickname" placeholder="点击设置昵称" placeholder-style="color: rgba(255,255,255,.75)" maxlength="30" @blur="onNicknameBlur" />
					<text v-if="member.title" class="title-badge" @tap="goTitles">{{ member.title }}</text>
				</view>
				<text class="user-tip">{{ member.memberNo ? member.memberNo + ' · ' : '' }}{{ member.phoneBound ? member.phone : '未绑定手机号' }}</text>
			</view>
			<button v-if="!member.phoneBound" class="login-btn" open-type="getPhoneNumber" :loading="binding" :disabled="binding" @getphonenumber="onGetPhone">
				<uni-icons v-if="!binding" type="phone-filled" size="16" color="#007AFF"></uni-icons>
				<text>绑定手机号</text>
			</button>
		</view>

		<!-- 资产（PRD 7.11）：余额（本金 / 赠送金 / 返利金）、可提现金额、可用积分、冻结积分，进入充值、提现、积分明细 -->
		<view class="assets">
			<view class="stat">
				<view class="stat-item" @tap="goBalance">
					<text class="stat-num">¥{{ money(assets.balance) }}</text>
					<text class="stat-label">余额</text>
				</view>
				<view class="stat-divider"></view>
				<view class="stat-item" @tap="goPoints">
					<text class="stat-num">{{ assets.points }}</text>
					<text class="stat-label">可用积分</text>
				</view>
				<view class="stat-divider"></view>
				<view class="stat-item">
					<text class="stat-num">{{ assets.frozenPoints }}</text>
					<text class="stat-label">冻结积分</text>
				</view>
			</view>
			<view class="parts" @tap="goBalance">
				<text>本金 ¥{{ money(assets.principal) }}</text>
				<text>赠送金 ¥{{ money(assets.gift) }}</text>
				<text>返利金 ¥{{ money(assets.rebate) }}</text>
			</view>
			<view class="wallet">
				<view class="wallet-info">
					<text class="wallet-label">可提现金额</text>
					<text class="wallet-num">¥{{ money(assets.withdrawable) }}</text>
				</view>
				<button class="wallet-btn ghost" @tap="goWithdraw">提现</button>
				<button class="wallet-btn" @tap="goRecharge">充值</button>
			</view>
		</view>

		<!-- 个人入口：图标宫格，消息中心的未读数显示在图标右上角 -->
		<view class="services">
			<view class="service" v-for="s in services" :key="s.label" hover-class="pressed" @tap="openService(s)">
				<view class="service-icon" :style="{ background: s.bg }">
					<uni-icons :type="s.icon" size="24" :color="s.color"></uni-icons>
					<text v-if="s.unread && unread" class="unread">{{ unread > 99 ? '99+' : unread }}</text>
				</view>
				<text class="service-label">{{ s.label }}</text>
			</view>
		</view>

		<!-- 门店相关 -->
		<view class="menu">
			<view class="menu-item" hover-class="menu-item-hover" @tap="goCoupons">
				<view class="menu-icon" style="background:#FFF1F0;">
					<uni-icons type="gift-filled" size="18" color="#FF4D4F"></uni-icons>
				</view>
				<text class="menu-label">我的优惠券 / 领券中心</text>
				<text v-if="usableCoupons" class="menu-value" style="color:#FF4D4F;font-weight:600;">{{ usableCoupons }} 张可用</text>
				<uni-icons type="right" size="14" color="#C0C6CF"></uni-icons>
			</view>
			<view class="menu-item" hover-class="menu-item-hover" @tap="goBooking">
				<view class="menu-icon" style="background:#EAF3FF;">
					<uni-icons type="calendar-filled" size="18" color="#007AFF"></uni-icons>
				</view>
				<text class="menu-label">到店预约</text>
				<uni-icons type="right" size="14" color="#C0C6CF"></uni-icons>
			</view>
			<view class="menu-item" hover-class="menu-item-hover" @tap="openMap">
				<view class="menu-icon" style="background:#E9FBEF;">
					<uni-icons type="location-filled" size="18" color="#3EB75F"></uni-icons>
				</view>
				<text class="menu-label">门店导航</text>
				<uni-icons type="right" size="14" color="#C0C6CF"></uni-icons>
			</view>
			<view class="menu-item" hover-class="menu-item-hover" @tap="callPhone">
				<view class="menu-icon" style="background:#FFF4E0;">
					<uni-icons type="phone-filled" size="18" color="#FF9500"></uni-icons>
				</view>
				<text class="menu-label">电话联系门店</text>
				<text class="menu-value">{{ store.phone }}</text>
			</view>
			<button class="menu-item contact-btn" hover-class="menu-item-hover" open-type="contact">
				<view class="menu-icon" style="background:#E6F7FF;">
					<uni-icons type="chat-filled" size="18" color="#1677FF"></uni-icons>
				</view>
				<text class="menu-label">微信在线客服</text>
				<text class="menu-value">文字/发图咨询</text>
				<uni-icons type="right" size="14" color="#C0C6CF"></uni-icons>
			</button>
			<view v-if="store.serviceQr" class="menu-item" hover-class="menu-item-hover" @tap="openServiceQr">
				<view class="menu-icon" style="background:#E9FBEF;">
					<uni-icons type="weixin" size="18" color="#07C160"></uni-icons>
				</view>
				<text class="menu-label">添加店长微信</text>
				<text class="menu-value">长按识别二维码</text>
				<uni-icons type="right" size="14" color="#C0C6CF"></uni-icons>
			</view>
		</view>

		<view class="agreements">
			<text @tap="openAgreement('USER')">用户协议</text>
			<text class="agreements-split">|</text>
			<text @tap="openAgreement('PRIVACY')">隐私政策</text>
			<text class="agreements-split">|</text>
			<text @tap="openAgreement('STORED')">储值协议</text>
			<text class="agreements-split">|</text>
			<text @tap="openAgreement('BOUNTY')">悬赏规则</text>
		</view>

		<text class="foot">{{ footText }}</text>
	</view>
</template>

<script>
	import { STORE } from '@/common/data.js'
	import { authState, goLogin, setMember } from '@/utils/auth.js'
	import { resolveUrl } from '@/utils/request.js'
	import { preloadTemplates, requestSubscribe } from '@/utils/subscribe.js'
	import { bindPhone, updateNickname, uploadAvatar } from '@/api/auth.js'
	import { getAssets } from '@/api/member.js'
	import { getUnread } from '@/api/message.js'
	import { getUsableCouponCount } from '@/api/coupon.js'
	import { getHomeContent } from '@/api/home.js'

	export default {
		data() {
			return {
				auth: authState,
				store: STORE,
				assets: { points: 0, frozenPoints: 0, balance: 0, principal: 0, gift: 0, rebate: 0, withdrawable: 0 },
				unread: 0,
				usableCoupons: 0,
				binding: false,
				// 个人入口（PRD 7.11）；unread 为 true 的一项在图标上显示未读消息数
				services: [
					{ label: '会员码', icon: 'scan', color: '#007AFF', bg: '#EAF3FF', url: '/pages/code/code' },
					{ label: '我的积分', icon: 'wallet-filled', color: '#3EB75F', bg: '#E9FBEF', url: '/pages/points/points' },
					{ label: '消费记录', icon: 'list', color: '#FF8A1F', bg: '#FFF1E0', url: '/pages/records/records' },
					{ label: '我的悬赏', icon: 'star-filled', color: '#F5A800', bg: '#FFF7D9', url: '/pages/bounty-mine/bounty-mine' },
					{ label: '兑换记录', icon: 'gift-filled', color: '#FF5C8A', bg: '#FFEAF1', url: '/pages/exchange-orders/exchange-orders' },
					{ label: '消息中心', icon: 'chatbubble-filled', color: '#12A9C4', bg: '#E0F7FA', url: '/pages/messages/messages', unread: true },
					{ label: '我的称号', icon: 'medal-filled', color: '#8E5CD9', bg: '#F1EAFF', url: '/pages/titles/titles' },
					{ label: '邀请好友', icon: 'personadd-filled', color: '#FF6A3D', bg: '#FFF1E8', url: '/pages/invite/invite' }
				]
			}
		},
		computed: {
			member() { return this.auth.member },
			avatarUrl() { return this.member ? resolveUrl(this.member.avatar) : '' },
			// 后台填的门店名称已经带品牌名时不再重复拼一遍
			footText() {
				const name = this.store.name || ''
				return name.includes('燃尽了豆') ? name : `燃尽了豆 · ${name}`
			}
		},
		onShow() {
			preloadTemplates()
			this.loadAssets()
			this.loadUnread()
			this.loadCoupons()
			this.loadStore()
		},
		methods: {
			// 门店信息（PRD 7.11）：后台「业务规则」配置，接口没返回时保留默认值
			async loadStore() {
				try {
					const res = await getHomeContent(false)
					if (res.store && res.store.name) this.store = Object.assign({}, this.store, res.store)
				} catch (e) {}
			},
			async loadAssets() {
				try { this.assets = await getAssets(false) } catch (e) {}
			},
			async loadUnread() {
				try { this.unread = (await getUnread()).unread } catch (e) {}
			},
			async loadCoupons() {
				try { this.usableCoupons = (await getUsableCouponCount()).usable || 0 } catch (e) {}
			},
			goCoupons() { uni.navigateTo({ url: '/pages/coupons/coupons' }) },
			openService(s) {
				if (s.url === '/pages/code/code') requestSubscribe(['SETTLE'])
				uni.navigateTo({ url: s.url })
			},
			goLogin,
			goPoints() { uni.navigateTo({ url: '/pages/points/points' }) },
			goBalance() { uni.navigateTo({ url: '/pages/balance/balance' }) },
			goTitles() { uni.navigateTo({ url: '/pages/titles/titles' }) },
			goRecharge() { uni.navigateTo({ url: '/pages/recharge/recharge' }) },
			goWithdraw() { uni.navigateTo({ url: '/pages/withdraw/withdraw' }) },
			openAgreement(code) { uni.navigateTo({ url: '/pages/agreement/agreement?code=' + code }) },
			money(value) { return Number(value || 0).toFixed(2) },
			goBooking() { uni.navigateTo({ url: '/pages/booking/booking' }) },
			async onGetPhone(e) {
				// 用户拒绝授权时没有 code
				const code = e.detail && e.detail.code
				if (!code) {
					uni.showToast({ title: '已取消授权', icon: 'none' })
					return
				}
				this.binding = true
				try {
					setMember(await bindPhone(code))
					uni.showToast({ title: '绑定成功', icon: 'success' })
				} catch (err) {
				} finally {
					this.binding = false
				}
			},
			async onChooseAvatar(e) {
				const filePath = e.detail && e.detail.avatarUrl
				if (!filePath) return
				uni.showLoading({ title: '上传中...' })
				try {
					setMember(await uploadAvatar(filePath))
				} catch (err) {
				} finally {
					uni.hideLoading()
				}
			},
			async onNicknameBlur(e) {
				const nickname = (e.detail.value || '').trim()
				if (!nickname || nickname === this.member.nickname) return
				try {
					setMember(await updateNickname(nickname))
				} catch (err) {}
			},
			openMap() {
				// 门店坐标由后台配置，没填时不要打开 (0,0)
				if (!Number(this.store.latitude) || !Number(this.store.longitude)) {
					return uni.showToast({ title: '门店坐标未配置，请电话联系门店', icon: 'none' })
				}
				uni.openLocation({
					latitude: Number(this.store.latitude),
					longitude: Number(this.store.longitude),
					name: this.store.name,
					address: this.store.address,
					scale: 16
				})
			},
			callPhone() { uni.makePhoneCall({ phoneNumber: this.store.phone }) },
			openServiceQr() {
				const url = resolveUrl(this.store.serviceQr)
				if (url) uni.previewImage({ urls: [url], current: url })
			}
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	.page {
		min-height: 100vh;
		padding: 0 24rpx 48rpx;
		box-sizing: border-box;
		@include page-top-fade;
	}

	.pressed { opacity: .75; }

	.user {
		margin-top: 16rpx;
		padding: 40rpx 28rpx;
		display: flex;
		align-items: center;
		gap: 24rpx;
		@include hero-card;

		&-avatar {
			flex-shrink: 0;
			width: 112rpx; height: 112rpx;
			background: rgba(255, 255, 255, .28);
			border-radius: 50%;
			display: flex; align-items: center; justify-content: center;
		}
		&-info { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 10rpx; }
		&-name { font-size: 34rpx; font-weight: 700; }
		&-tip { font-size: 22rpx; opacity: .88; }
	}
	.hero-bg { @include card-bg; }

	.login-btn {
		@include btn-reset;
		flex-shrink: 0;
		display: flex; align-items: center; gap: 8rpx;
		height: 64rpx; line-height: 64rpx;
		padding: 0 26rpx;
		font-size: 24rpx; font-weight: 600; color: $c-primary;
		background: #fff;
		border-radius: 32rpx;

		&::after { border: none; }
	}

	.avatar-btn {
		position: relative;
		padding: 0;
		margin: 0;
		overflow: visible;
		line-height: normal;

		&::after { border: none; }
	}
	.avatar-img { width: 112rpx; height: 112rpx; border: 4rpx solid rgba(255, 255, 255, .65); border-radius: 50%; box-sizing: border-box; }
	.avatar-edit {
		position: absolute; right: -2rpx; bottom: -2rpx;
		width: 36rpx; height: 36rpx;
		background: #fff;
		border-radius: 50%;
		box-shadow: 0 4rpx 10rpx rgba(0, 60, 140, .2);
		display: flex; align-items: center; justify-content: center;
	}
	.nickname-input { flex: 1; min-width: 0; height: 48rpx; color: #fff; }
	.name-line { display: flex; align-items: center; gap: 12rpx; }
	.title-badge { flex-shrink: 0; font-size: 20rpx; padding: 2rpx 14rpx; background: rgba(255, 255, 255, .24); border-radius: 16rpx; }

	.assets {
		margin-top: 24rpx;
		padding: 36rpx 28rpx 28rpx;
		@include card;
	}

	.stat {
		display: flex;
		align-items: center;

		&-item { flex: 1; min-width: 0; display: flex; flex-direction: column; align-items: center; gap: 8rpx; }
		&-num { font-size: 36rpx; font-weight: 700; line-height: 1.2; color: $c-title; }
		&-label { font-size: 22rpx; color: $c-sub; }
		&-divider { width: 1rpx; height: 48rpx; background: $c-line; }
	}

	.parts {
		margin-top: 32rpx;
		padding: 18rpx 24rpx;
		display: flex;
		justify-content: space-between;
		font-size: 22rpx;
		color: $c-text;
		background: $c-fill;
		border-radius: 16rpx;
	}

	.wallet {
		margin-top: 28rpx;
		display: flex;
		align-items: center;
		gap: 16rpx;

		&-info { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4rpx; }
		&-label { font-size: 22rpx; color: $c-sub; }
		&-num { font-size: 34rpx; font-weight: 700; color: $c-title; }
		&-btn {
			@include btn-reset;
			flex-shrink: 0;
			height: 68rpx; line-height: 68rpx; padding: 0 40rpx;
			font-size: 26rpx; font-weight: 600; color: #fff;
			background: $grad-primary;
			border-radius: 34rpx;
			box-shadow: 0 8rpx 18rpx rgba(0, 122, 255, .22);

			&::after { border: none; }
			&.ghost { color: $c-primary; background: $c-primary-soft; box-shadow: none; }
		}
	}

	.services {
		margin-top: 24rpx;
		padding: 16rpx 8rpx;
		display: flex;
		flex-wrap: wrap;
		@include card;
	}
	.service {
		width: 25%;
		padding: 20rpx 0;
		display: flex;
		flex-direction: column;
		align-items: center;

		&-icon {
			position: relative;
			width: 88rpx; height: 88rpx;
			display: flex; align-items: center; justify-content: center;
			border-radius: 28rpx;
		}
		&-label { margin-top: 14rpx; font-size: 24rpx; color: $c-text; }
	}

	.unread {
		position: absolute; top: -10rpx; right: -14rpx;
		min-width: 34rpx; height: 34rpx; padding: 0 8rpx;
		line-height: 30rpx; text-align: center;
		font-size: 20rpx; color: #fff;
		background: $c-danger;
		border: 2rpx solid #fff;
		border-radius: 17rpx;
		box-sizing: border-box;
	}

	.menu {
		margin-top: 24rpx;
		overflow: hidden;
		@include card;

		&-item {
			padding: 26rpx 28rpx;
			display: flex;
			align-items: center;
			gap: 20rpx;
		}
		&-item + &-item { border-top: 1rpx solid $c-line; }
		&-item-hover { background: $c-fill; }
		&-icon {
			flex-shrink: 0;
			width: 60rpx; height: 60rpx;
			border-radius: 20rpx;
			display: flex; align-items: center; justify-content: center;
		}
		&-label { flex: 1; font-size: 28rpx; color: $c-title; text-align: left; }
		&-value { font-size: 24rpx; color: $c-sub; }
	}
	.contact-btn {
		margin: 0;
		width: 100%;
		background: transparent;
		border-radius: 0;
		line-height: normal;
		border-top: 1rpx solid $c-line;

		&::after { border: none; }
	}

	.agreements {
		margin-top: 40rpx;
		display: flex;
		justify-content: center;
		align-items: center;
		gap: 20rpx;
		font-size: 22rpx;
		color: $c-sub;

		&-split { color: $c-faint; }
	}

	.foot {
		display: block;
		margin-top: 20rpx;
		text-align: center;
		font-size: 22rpx;
		color: $c-faint;
	}
</style>
