Page({
  data: {
    appName: '有没有过期',
    version: 'v1.0.1',
    description: '帮助您管理日常物品保质期，减少浪费，让库存更可控、更安心。',
    changelog: [
      {
        version: '1.0.1',
        date: '2026-02-06',
        content: '优化页面体验；邮箱绑定采用更安全的验证处理；修复若干已知问题，提升稳定性。'
      },
      {
        version: '1.0.0',
        date: '2025-02-01',
        content: '正式版发布：支持物品管理、扫码添加、过期提醒和邮箱通知功能。'
      }
    ],
    icp: require('../../config.js').icp
  }
})

