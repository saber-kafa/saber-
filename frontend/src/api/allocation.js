import request from './request'

/** 手工分配 */
export const manualAllocate = (data) => request.post('/allocations/manual', data)

/** 自动分配 */
export const autoAllocate = (data) => request.post('/allocations/auto', data)

/** 调宿 */
export const adjustAllocation = (data) => request.post('/allocations/adjust', data)

/** 退宿 */
export const checkoutAllocation = (data) => request.post('/allocations/checkout', data)

/** 分配记录分页 */
export const getAllocations = (params) => request.get('/allocations', { params })

/** 某学生的分配历史 */
export const getStudentAllocations = (studentId) => request.get(`/allocations/student/${studentId}`)
