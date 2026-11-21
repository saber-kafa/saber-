<template>
  <div>
    <div class="page-card">
      <div class="page-title"><el-icon><Switch /></el-icon>寝室分配管理</div>

      <el-tabs v-model="activeTab" @tab-change="onTabChange">
        <!-- ============ 手工分配 ============ -->
        <el-tab-pane label="手工分配" name="manual">
          <el-alert
            type="info"
            :closable="false"
            class="mb-10"
            title="手工分配会经过数据库触发器的容量、性别、床位占用校验，校验失败会返回中文提示。"
          />
          <el-form label-width="100px" style="max-width: 660px">
            <el-form-item label="选择学生">
              <el-select
                v-model="manual.studentId"
                filterable
                placeholder="请选择未分配寝室的学生"
                style="width: 100%"
                @change="onManualStudentChange"
              >
                <el-option
                  v-for="s in unassignedStudents"
                  :key="s.id"
                  :label="`${s.studentNo} ${s.name}（${s.gender} · ${s.className || '-'}）`"
                  :value="s.id"
                />
              </el-select>
              <div v-if="unassignedStudents.length === 0" class="muted mt-10">
                当前没有待分配的学生
              </div>
            </el-form-item>
            <el-form-item v-if="manualStudent" label="学生信息">
              <span class="muted">
                {{ manualStudent.gender }} · {{ manualStudent.major || '-' }} ·
                {{ manualStudent.className || '-' }} · {{ manualStudent.ethnicity }}
              </span>
            </el-form-item>
            <el-form-item label="可用寝室">
              <el-select v-model="manual.roomId" filterable placeholder="请选择寝室" style="width: 100%">
                <el-option
                  v-for="r in manualRooms"
                  :key="r.id"
                  :label="`${r.apartmentNo}-${r.roomNo}（${r.genderType}，空 ${r.freeCount} 床，${r.fee} 元）`"
                  :value="r.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="床位号">
              <el-radio-group v-model="manual.bedNo">
                <el-radio v-for="b in manualFreeBeds" :key="b" :value="b">{{ b }} 号床</el-radio>
                <span v-if="manualFreeBeds.length === 0" class="muted">请先选择寝室</span>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="备注">
              <el-input v-model="manual.remark" type="textarea" :rows="2" placeholder="可选，例如：辅导员安排" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="submitting" @click="submitManual">确认分配</el-button>
              <el-button @click="resetManual">重置</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- ============ 自动分配 ============ -->
        <el-tab-pane label="自动分配" name="auto">
          <el-alert
            type="success"
            :closable="false"
            class="mb-10"
            title="分配规则：性别匹配 → 同专业/同班级优先 → 同民族优先 → 低楼层低费用 → 减少碎片床位；已入住学生不会被重复分配。"
          />
          <el-form :inline="true" class="search-bar">
            <el-form-item label="公寓">
              <el-select v-model="auto.apartmentId" placeholder="全部公寓" clearable style="width: 190px">
                <el-option
                  v-for="a in apartmentOptions"
                  :key="a.id"
                  :label="`${a.apartmentNo} ${a.name}`"
                  :value="a.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="性别">
              <el-select v-model="auto.gender" placeholder="不限" clearable style="width: 100px">
                <el-option label="男" value="男" />
                <el-option label="女" value="女" />
              </el-select>
            </el-form-item>
            <el-form-item label="专业">
              <el-input v-model="auto.major" placeholder="不限" clearable style="width: 140px" />
            </el-form-item>
            <el-form-item label="班级">
              <el-input v-model="auto.className" placeholder="不限" clearable style="width: 130px" />
            </el-form-item>
            <el-form-item label="策略">
              <el-select v-model="auto.strategy" style="width: 150px">
                <el-option label="综合最优" value="BALANCE" />
                <el-option label="同班优先" value="CLASS_FIRST" />
                <el-option label="低楼层优先" value="FLOOR_FIRST" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="autoLoading" @click="runAutoByFilter">按条件自动分配</el-button>
            </el-form-item>
          </el-form>

          <el-divider content-position="left">勾选学生进行自动分配</el-divider>
          <el-table :data="unassignedStudents" border size="small" max-height="260" @selection-change="onAutoSelectionChange">
            <el-table-column type="selection" width="46" />
            <el-table-column prop="studentNo" label="学号" width="110" />
            <el-table-column prop="name" label="姓名" width="90" />
            <el-table-column prop="gender" label="性别" width="70" />
            <el-table-column prop="ethnicity" label="民族" width="80" />
            <el-table-column prop="major" label="专业" min-width="150" show-overflow-tooltip />
            <el-table-column prop="className" label="班级" width="110" />
          </el-table>
          <div class="mt-10">
            <el-button
              type="success"
              :disabled="autoSelection.length === 0"
              :loading="autoLoading"
              @click="runAutoBySelection"
            >
              分配选中 {{ autoSelection.length }} 人
            </el-button>
          </div>

          <div v-if="autoResult" class="mt-10">
            <el-alert
              :title="`自动分配结果：成功 ${autoResult.successCount} 人，失败 ${autoResult.failCount} 人`"
              :type="autoResult.failCount > 0 ? 'warning' : 'success'"
              :closable="false"
              show-icon
            />
            <el-table :data="autoResult.items" border size="small" max-height="320" class="mt-10">
              <el-table-column prop="studentNo" label="学号" width="110" />
              <el-table-column prop="studentName" label="姓名" width="90" />
              <el-table-column prop="className" label="班级" width="110" />
              <el-table-column label="结果" width="90" align="center">
                <template #default="{ row }">
                  <el-tag size="small" :type="row.success ? 'success' : 'danger'">
                    {{ row.success ? '成功' : '失败' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="分配寝室" width="160">
                <template #default="{ row }">
                  <span v-if="row.success">{{ row.apartmentNo }}-{{ row.roomNo }} · {{ row.bedNo }} 号床</span>
                  <span v-else class="muted">-</span>
                </template>
              </el-table-column>
              <el-table-column prop="reason" label="说明 / 失败原因" min-width="220" show-overflow-tooltip />
            </el-table>
          </div>
        </el-tab-pane>

        <!-- ============ 调宿 ============ -->
        <el-tab-pane label="调宿" name="adjust">
          <el-form label-width="100px" style="max-width: 660px">
            <el-form-item label="选择学生">
              <el-select
                v-model="adjust.studentId"
                filterable
                placeholder="请选择已入住的学生"
                style="width: 100%"
                @change="onAdjustStudentChange"
              >
                <el-option
                  v-for="s in residentStudents"
                  :key="s.id"
                  :label="`${s.studentNo} ${s.name}（当前 ${s.apartmentNo}-${s.roomNo} ${s.bedNo}号床）`"
                  :value="s.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="新寝室">
              <el-select v-model="adjust.roomId" filterable placeholder="请选择目标寝室" style="width: 100%">
                <el-option
                  v-for="r in adjustRooms"
                  :key="r.id"
                  :label="`${r.apartmentNo}-${r.roomNo}（${r.genderType}，空 ${r.freeCount} 床）`"
                  :value="r.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="床位号">
              <el-radio-group v-model="adjust.bedNo">
                <el-radio v-for="b in adjustFreeBeds" :key="b" :value="b">{{ b }} 号床</el-radio>
                <span v-if="adjustFreeBeds.length === 0" class="muted">请先选择寝室</span>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="备注">
              <el-input v-model="adjust.remark" type="textarea" :rows="2" placeholder="可选" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="submitting" @click="submitAdjust">确认调宿</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- ============ 退宿 ============ -->
        <el-tab-pane label="退宿" name="checkout">
          <el-alert
            type="warning"
            :closable="false"
            class="mb-10"
            title="退宿会写入一条 CHECKOUT 分配记录，把原有效记录置为已结束，并由触发器把寝室已住人数减 1、释放床位。"
          />
          <el-form label-width="100px" style="max-width: 660px">
            <el-form-item label="选择学生">
              <el-select
                v-model="checkout.studentId"
                filterable
                placeholder="请选择已入住的学生"
                style="width: 100%"
                @change="onCheckoutStudentChange"
              >
                <el-option
                  v-for="s in residentStudents"
                  :key="s.id"
                  :label="`${s.studentNo} ${s.name}（${s.apartmentNo}-${s.roomNo} ${s.bedNo}号床）`"
                  :value="s.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item v-if="checkoutStudent" label="退宿床位">
              <el-tag type="warning">
                {{ checkoutStudent.apartmentNo }}-{{ checkoutStudent.roomNo }} · {{ checkoutStudent.bedNo }} 号床
              </el-tag>
            </el-form-item>
            <el-form-item label="退宿原因">
              <el-input v-model="checkout.remark" type="textarea" :rows="2" placeholder="如：毕业离校 / 休学" />
            </el-form-item>
            <el-form-item>
              <el-button type="danger" :loading="submitting" @click="submitCheckout">确认退宿</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- ============ 分配记录 ============ -->
    <div class="page-card">
      <div class="flex-between mb-10">
        <h3 style="margin: 0">分配记录查询</h3>
        <el-button :icon="Refresh" @click="loadRecords">刷新</el-button>
      </div>
      <el-form :inline="true" :model="recordQuery" class="search-bar">
        <el-form-item label="类型">
          <el-select v-model="recordQuery.allocationType" placeholder="全部" clearable style="width: 130px">
            <el-option label="自动分配" value="AUTO" />
            <el-option label="手工分配" value="MANUAL" />
            <el-option label="调宿" value="ADJUST" />
            <el-option label="退宿" value="CHECKOUT" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="recordQuery.status" placeholder="全部" clearable style="width: 120px">
            <el-option label="有效" value="ACTIVE" />
            <el-option label="已结束" value="ENDED" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input v-model="recordQuery.keyword" placeholder="学号/姓名/寝室号" clearable style="width: 180px" @keyup.enter="searchRecords" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="searchRecords">查询</el-button>
          <el-button :icon="Refresh" @click="resetRecords">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="recordLoading" :data="records" border stripe>
        <el-table-column prop="studentNo" label="学号" width="110" />
        <el-table-column prop="studentName" label="姓名" width="90" />
        <el-table-column prop="className" label="班级" width="110" />
        <el-table-column label="公寓-寝室" width="150">
          <template #default="{ row }">{{ row.apartmentNo || '-' }}-{{ row.roomNo || '-' }}</template>
        </el-table-column>
        <el-table-column prop="bedNo" label="床位" width="70" align="center" />
        <el-table-column prop="allocationTypeName" label="类型" width="100" align="center" />
        <el-table-column prop="allocatedBy" label="操作人" width="110" />
        <el-table-column prop="allocatedAt" label="分配时间" width="170" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 'ACTIVE' ? 'success' : 'info'">
              {{ row.status === 'ACTIVE' ? '有效' : '已结束' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip />
      </el-table>

      <div class="table-footer">
        <el-pagination
          v-model:current-page="recordPage"
          v-model:page-size="recordSize"
          :page-sizes="[10, 20, 50]"
          :total="recordTotal"
          layout="total, sizes, prev, pager, next"
          background
          @size-change="loadRecords"
          @current-change="loadRecords"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Search, Switch } from '@element-plus/icons-vue'
import { getApartmentOptions } from '@/api/apartment'
import { getStudents } from '@/api/student'
import { getAvailableRooms } from '@/api/room'
import {
  adjustAllocation,
  autoAllocate,
  checkoutAllocation,
  getAllocations,
  manualAllocate
} from '@/api/allocation'

const activeTab = ref('manual')
const submitting = ref(false)
const autoLoading = ref(false)
const apartmentOptions = ref([])

const unassignedStudents = ref([])
const residentStudents = ref([])

const manual = reactive({ studentId: null, roomId: null, bedNo: null, remark: '' })
const manualRooms = ref([])
const manualStudent = computed(() => unassignedStudents.value.find((s) => s.id === manual.studentId) || null)
const manualFreeBeds = computed(() => {
  const room = manualRooms.value.find((r) => r.id === manual.roomId)
  return room ? room.freeBeds || [] : []
})

const auto = reactive({ apartmentId: null, gender: '', major: '', className: '', strategy: 'BALANCE' })
const autoSelection = ref([])
const autoResult = ref(null)

const adjust = reactive({ studentId: null, roomId: null, bedNo: null, remark: '' })
const adjustRooms = ref([])
const adjustFreeBeds = computed(() => {
  const room = adjustRooms.value.find((r) => r.id === adjust.roomId)
  return room ? room.freeBeds || [] : []
})

const checkout = reactive({ studentId: null, remark: '' })
const checkoutStudent = computed(() => residentStudents.value.find((s) => s.id === checkout.studentId) || null)

const records = ref([])
const recordTotal = ref(0)
const recordPage = ref(1)
const recordSize = ref(10)
const recordLoading = ref(false)
const recordQuery = reactive({ allocationType: '', status: '', keyword: '' })

async function loadStudents() {
  const [un, res] = await Promise.all([
    getStudents({ page: 1, size: 200, onlyUnassigned: true }),
    getStudents({ page: 1, size: 200, status: '已入住' })
  ])
  unassignedStudents.value = un.records || []
  residentStudents.value = res.records || []
}

async function loadRecords() {
  recordLoading.value = true
  try {
    const data = await getAllocations({
      page: recordPage.value,
      size: recordSize.value,
      allocationType: recordQuery.allocationType || undefined,
      status: recordQuery.status || undefined,
      keyword: recordQuery.keyword || undefined
    })
    records.value = data.records || []
    recordTotal.value = data.total || 0
  } finally {
    recordLoading.value = false
  }
}

function searchRecords() {
  recordPage.value = 1
  loadRecords()
}

function resetRecords() {
  recordQuery.allocationType = ''
  recordQuery.status = ''
  recordQuery.keyword = ''
  recordPage.value = 1
  loadRecords()
}

async function onManualStudentChange(studentId) {
  manual.roomId = null
  manual.bedNo = null
  manualRooms.value = []
  const student = unassignedStudents.value.find((s) => s.id === studentId)
  if (!student) return
  manualRooms.value = (await getAvailableRooms({ gender: student.gender })) || []
}

async function onAdjustStudentChange(studentId) {
  adjust.roomId = null
  adjust.bedNo = null
  adjustRooms.value = []
  const student = residentStudents.value.find((s) => s.id === studentId)
  if (!student) return
  const rooms = (await getAvailableRooms({ gender: student.gender })) || []
  // 换床位场景：当前寝室也要在候选里（后端允许同寝室调床位）
  adjustRooms.value = rooms
}

function onCheckoutStudentChange() {
  // 仅用于展示
}

function onAutoSelectionChange(selection) {
  autoSelection.value = selection
}

function onTabChange() {
  autoResult.value = null
}

function resetManual() {
  manual.studentId = null
  manual.roomId = null
  manual.bedNo = null
  manual.remark = ''
  manualRooms.value = []
}

async function submitManual() {
  if (!manual.studentId) {
    ElMessage.warning('请选择学生')
    return
  }
  if (!manual.roomId) {
    ElMessage.warning('请选择寝室')
    return
  }
  submitting.value = true
  try {
    await manualAllocate({
      studentId: manual.studentId,
      roomId: manual.roomId,
      bedNo: manual.bedNo,
      remark: manual.remark
    })
    ElMessage.success('分配成功')
    resetManual()
    await Promise.all([loadStudents(), loadRecords()])
  } catch (e) {
    /* ignore */
  } finally {
    submitting.value = false
  }
}

async function runAutoByFilter() {
  autoLoading.value = true
  autoResult.value = null
  try {
    const data = await autoAllocate({
      apartmentId: auto.apartmentId || null,
      gender: auto.gender || null,
      major: auto.major || null,
      className: auto.className || null,
      strategy: auto.strategy
    })
    autoResult.value = data
    if (data.total === 0) {
      ElMessage.info('没有符合条件的待分配学生')
    } else {
      ElMessage.success(`成功 ${data.successCount} 人，失败 ${data.failCount} 人`)
    }
    await Promise.all([loadStudents(), loadRecords()])
  } catch (e) {
    /* ignore */
  } finally {
    autoLoading.value = false
  }
}

async function runAutoBySelection() {
  if (autoSelection.value.length === 0) {
    ElMessage.warning('请先勾选学生')
    return
  }
  autoLoading.value = true
  autoResult.value = null
  try {
    const data = await autoAllocate({
      studentIds: autoSelection.value.map((s) => s.id),
      apartmentId: auto.apartmentId || null,
      strategy: auto.strategy
    })
    autoResult.value = data
    ElMessage.success(`成功 ${data.successCount} 人，失败 ${data.failCount} 人`)
    await Promise.all([loadStudents(), loadRecords()])
  } catch (e) {
    /* ignore */
  } finally {
    autoLoading.value = false
  }
}

async function submitAdjust() {
  if (!adjust.studentId) {
    ElMessage.warning('请选择学生')
    return
  }
  if (!adjust.roomId) {
    ElMessage.warning('请选择目标寝室')
    return
  }
  submitting.value = true
  try {
    await adjustAllocation({
      studentId: adjust.studentId,
      roomId: adjust.roomId,
      bedNo: adjust.bedNo,
      remark: adjust.remark
    })
    ElMessage.success('调宿成功')
    adjust.studentId = null
    adjust.roomId = null
    adjust.bedNo = null
    adjust.remark = ''
    await Promise.all([loadStudents(), loadRecords()])
  } catch (e) {
    /* ignore */
  } finally {
    submitting.value = false
  }
}

async function submitCheckout() {
  if (!checkout.studentId) {
    ElMessage.warning('请选择学生')
    return
  }
  try {
    await ElMessageBox.confirm('确定办理退宿吗？退宿后床位将被释放。', '退宿确认', {
      type: 'warning',
      confirmButtonText: '确定',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  submitting.value = true
  try {
    await checkoutAllocation({ studentId: checkout.studentId, remark: checkout.remark })
    ElMessage.success('退宿成功，床位已释放')
    checkout.studentId = null
    checkout.remark = ''
    await Promise.all([loadStudents(), loadRecords()])
  } catch (e) {
    /* ignore */
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  try {
    apartmentOptions.value = (await getApartmentOptions()) || []
  } catch (e) {
    /* ignore */
  }
  await Promise.all([loadStudents(), loadRecords()])
})
</script>
