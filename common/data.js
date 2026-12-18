// 门店信息的本地默认值
// 实际数据以后台「系统管理 → 业务规则 → 门店信息」为准，页面通过 /app/home/content 读取；
// 接口没返回或请求失败时用这里的值兜底，避免页面空白。
// 公告、活动轮播见 api/home.js。

/* ===================== 门店 ===================== */
export const STORE = {
	name: '燃尽了豆',
	address: '山东省潍坊市寿光市巨能城天玺苑s3号楼沿街商业s08号商铺',
	phone: '15863663628',
	hours: '周一至周日 10:00 - 20:00',
	latitude: 36.87886,
	longitude: 118.76927
}

/* ===================== 团购套餐 ===================== */
// 套餐封面的默认图：后台「门店运营 → 团购套餐」没传封面时，按项目显示这里的图
export const PACKAGE_COVERS = {
	BEAD: '/static/img/package-bead.jpg',
	NAIL: '/static/img/package-nail.jpg'
}
