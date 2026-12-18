// 保存图片到相册（会员码、邀请海报共用）
// 用户拒绝过相册权限后，微信不会再弹授权框，只会直接失败：这时引导去设置页打开

export function saveToAlbum(filePath) {
	uni.saveImageToPhotosAlbum({
		filePath,
		success: () => uni.showToast({ title: '已保存到相册', icon: 'success' }),
		fail: (err) => {
			const msg = (err && err.errMsg) || ''
			// 用户自己点了取消，不用提示
			if (/cancel/.test(msg)) return
			if (/system permission/.test(msg)) return uni.showToast({ title: '请在手机系统设置里允许微信访问相册', icon: 'none' })
			if (!/auth den|authorize no response/.test(msg)) return uni.showToast({ title: '保存失败，请重试', icon: 'none' })
			uni.showModal({
				title: '需要相册权限',
				content: '保存图片需要相册权限，请在设置里打开后再保存。',
				confirmText: '去设置',
				success: (res) => { if (res.confirm) uni.openSetting() }
			})
		}
	})
}
