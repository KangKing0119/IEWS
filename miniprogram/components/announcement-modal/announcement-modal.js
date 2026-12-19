// components/announcement-modal/announcement-modal.js
Component({
  properties: {
    show: {
      type: Boolean,
      value: false
    },
    announcements: {
      type: Array,
      value: []
    }
  },

  data: {
    currentIndex: 0
  },

  methods: {
    // 阻止冒泡
    stopPropagation() {
      // 阻止事件冒泡，防止点击内容区关闭弹窗
    },

    // 关闭弹窗
    closeModal() {
      this.setData({ currentIndex: 0 })
      this.triggerEvent('close')
    },

    // 上一条公告
    prevAnnouncement() {
      if (this.data.currentIndex > 0) {
        this.setData({
          currentIndex: this.data.currentIndex - 1
        })
      }
    },

    // 下一条公告
    nextAnnouncement() {
      if (this.data.currentIndex < this.properties.announcements.length - 1) {
        this.setData({
          currentIndex: this.data.currentIndex + 1
        })
      }
    },

    // 获取公告类型显示文本
    getTypeText(type) {
      const typeMap = {
        'SYSTEM': '系统通知',
        'MAINTENANCE': '维护通知',
        'FEATURE': '新功能',
        'OTHER': '其他'
      }
      return typeMap[type] || '通知'
    },

    // 获取优先级显示文本
    getPriorityText(priority) {
      const priorityMap = {
        0: '普通',
        1: '重要',
        2: '紧急'
      }
      return priorityMap[priority] || '普通'
    },

    // 格式化时间
    formatTime(dateStr) {
      if (!dateStr) return ''
      const date = new Date(dateStr)
      const year = date.getFullYear()
      const month = String(date.getMonth() + 1).padStart(2, '0')
      const day = String(date.getDate()).padStart(2, '0')
      const hour = String(date.getHours()).padStart(2, '0')
      const minute = String(date.getMinutes()).padStart(2, '0')
      return `${year}-${month}-${day} ${hour}:${minute}`
    }
  }
})
