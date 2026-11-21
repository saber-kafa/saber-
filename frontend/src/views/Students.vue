<template>
  <div>
    <div class="page-card">
      <div class="page-title">
        <el-icon><User /></el-icon>学生管理
      </div>

      <el-form :inline="true" :model="query" class="search-bar">
        <el-form-item label="学号/姓名">
          <el-input v-model="query.keyword" placeholder="学号或姓名" clearable style="width: 160px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="专业">
          <el-input v-model="query.major" placeholder="如 计算机" clearable style="width: 150px" />
        </el-form-item>
        <el-form-item label="班级">
          <el-input v-model="query.className" placeholder="如 计科2301" clearable style="width: 140px" />
        </el-form-item>
        <el-form-item label="公寓">
          <el-select v-model="query.apartmentId" placeholder="全部" clearable style="width: 170px">
            <el-option
              v-for="a in apartmentOptions"
              :key="a.id"
              :label="`${a.apartmentNo} ${a.name}`"
              :value="a.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px">
            <el-option label="未分配" value="未分配" />
            <el-option label="已入住" value="已入住" />
            <el-option label="退宿" value="退宿" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="search">查询</el-button>
          <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
          <el-button v-if="isAdmin" type="success" :icon="Plus" @click="openCreate">新增学生</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column type="index" label="#" width="52" align="center" />
        <el-table-column prop="studentNo" label="学号" width="110" />
        <el-table-column prop="name" label="姓名" width="90" />
        <el-table-column label="性别" width="72" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" :type="row.gender === '男' ? 'primary' : 'danger'">
              {{ row.gender }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="ethnicity" label="民族" width="80" />
        <el-table-column prop="major" label="专业" min-width="150" show-overflow-tooltip />
        <el-table-column prop="className" label="班级" width="110" />
        <el-table-column label="寝室 / 床位" width="160">
          <template #default="{ row }">
            <span v-if="row.roomId">{{ row.apartmentNo }}-{{ row.roomNo }} · {{ row.bedNo }} 号床</span>
            <span v-else class="muted">未分配</span>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="联系方式" width="130" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag
              size="small"
              :type="row.status === '已入住' ? 'success' : row.status === '退宿' ? 'info' : 'warning'"
            >
              {{ row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button v-if="!row.roomId" link type="primary" @click="openAllocate(row)">分配寝室</el-button>
            <el-button v-else link type="warning" @click="openAdjust(row)">调宿</el-button>
            <el-button v-if="row.roomId" link type="danger" @click="handleCheckout(row)">退宿</el-button>
            <el-button link type="info" @click="openHistory(row)">记录</el-button>
            <el-button v-if="isAdmin" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="isAdmin" link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-footer">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="load"
          @current-change="load"
        />
      </div>
    </div>

    <!-- 新增 / 编辑学生 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑学生' : '新增学生'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="学号" prop="studentNo">
              <el-input v-model="form.studentNo" placeholder="如 2023009" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="姓名" prop="name">
              <el-input v-model="form.name" placeholder="请输入姓名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="性别" prop="gender">
              <el-radio-group v-model="form.gender">
                <el-radio value="男">男</el-radio>
                <el-radio value="女">女</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="民族">
              <el-input v-model="form.ethnicity" placeholder="默认汉族" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="专业">
              <el-input v-model="form.major" placeholder="如 计算机科学与技术" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="班级">
              <el-input v-model="form.className" placeholder="如 计科2301" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="联系方式">
              <el-input v-model="form.phone" placeholder="如 13800000000" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-alert
          v-if="form.id"
          type="info"
          :closable="false"
          title="寝室信息请通过「分配寝室 / 调宿 / 退宿」操作变更，以保证分配记录与床位计数一致。"
        />
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>

    <!-- 分配 / 调宿 -->
    <el-dialog
      v-model="allocateVisible"
      :title="allocateMode === 'allocate' ? '分配寝室' : '调宿'"
      width="560px"
      destroy-on-close
    >
      <el-descriptions :column="2" border size="small" class="mb-10">
        <el-descriptions-item label="学生">{{ currentStudent.name }}</el-descriptions-item>
        <el-descriptions-item label="学号">{{ currentStudent.studentNo }}</el-descriptions-item>
        <el-descriptions-item label="性别">{{ currentStudent.gender }}</el-descriptions-item>
        <el-descriptions-item label="当前寝室">
          {{ currentStudent.roomId ? `${currentStudent.apartmentNo}-${currentStudent.roomNo}` : '未分配' }}
        </el-descriptions-item>
      </el-descriptions>

      <el-form label-width="90px">
        <el-form-item label="目标寝室">
          <el-select
            v-model="allocateForm.roomId"
            filterable
            placeholder="请选择可用寝室"
            style="width: 100%"
          >
            <el-option
              v-for="r in availableRooms"
              :key="r.id"
              :label="`${r.apartmentNo}-${r.roomNo}（${r.genderType}，空 ${r.freeCount} 床，${r.fee} 元）`"
              :value="r.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="床位号">
          <el-radio-group v-model="allocateForm.bedNo">
            <el-radio v-for="b in currentFreeBeds" :key="b" :value="b">{{ b }} 号床</el-radio>
            <span v-if="currentFreeBeds.length === 0" class="muted">请先选择寝室</span>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="allocateForm.remark" type="textarea" :rows="2" placeholder="可选" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="allocateVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitAllocate">确定</el-button>
      </template>
    </el-dialog>

    <!-- 分配历史 -->
    <el-dialog v-model="historyVisible" :title="`分配记录 - ${currentStudent.name || ''}`" width="820px">
      <el-table :data="history" border size="small" max-height="420">
        <el-table-column prop="allocationTypeName" label="类型" width="90" />
        <el-table-column label="寝室" width="150">
          <template #default="{ row }">
            {{ row.apartmentNo || '-' }}-{{ row.roomNo || '-' }}
            <span v-if="row.bedNo">· {{ row.bedNo }} 号床</span>
          </template>
        </el-table-column>
        <el-table-column prop="allocatedBy" label="操作人" width="110" />
        <el-table-column prop="allocatedAt" label="时间" width="170" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 'ACTIVE' ? 'success' : 'info'">
              {{ row.status === 'ACTIVE' ? '有效' : '已结束' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search, User } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { getApartmentOptions } from '@/api/apartment'
import {
  createStudent,
  deleteStudent,
  getStudents,
  updateStudent
} from '@/api/student'
import { getAvailableRooms } from '@/api/room'
import {
  adjustAllocation,
  checkoutAllocation,
  getStudentAllocations,
  manualAllocate
} from '@/api/allocation'

const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin)

const loading = ref(false)
const submitting = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const apartmentOptions = ref([])

const query = reactive({
  keyword: '',
  major: '',
  className: '',
  apartmentId: null,
  status: ''
})

const dialogVisible = ref(false)
const formRef = ref(null)
const form = reactive({
  id: null,
  studentNo: '',
  name: '',
  gender: '男',
  ethnicity: '汉族',
  major: '',
  className: '',
  phone: ''
})

const rules = {
  studentNo: [{ required: true, message: '请输入学号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }]
}

const allocateVisible = ref(false)
const allocateMode = ref('allocate')
const currentStudent = ref({})
const availableRooms = ref([])
const allocateForm = reactive({ roomId: null, bedNo: null, remark: '' })

const currentFreeBeds = computed(() => {
  const room = availableRooms.value.find((r) => r.id === allocateForm.roomId)
  return room ? room.freeBeds || [] : []
})

watch(
  () => allocateForm.roomId,
  () => {
    allocateForm.bedNo = currentFreeBeds.value.length > 0 ? currentFreeBeds.value[0] : null
  }
)

const historyVisible = ref(false)
const history = ref([])

async function load() {
  loading.value = true
  try {
    const data = await getStudents({
      page: page.value,
      size: size.value,
      keyword: query.keyword || undefined,
      major: query.major || undefined,
      className: query.className || undefined,
      apartmentId: query.apartmentId || undefined,
      status: query.status || undefined
    })
    rows.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function resetQuery() {
  query.keyword = ''
  query.major = ''
  query.className = ''
  query.apartmentId = null
  query.status = ''
  page.value = 1
  load()
}

function resetForm() {
  form.id = null
  form.studentNo = ''
  form.name = ''
  form.gender = '男'
  form.ethnicity = '汉族'
  form.major = ''
  form.className = ''
  form.phone = ''
}

function openCreate() {
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  form.id = row.id
  form.studentNo = row.studentNo
  form.name = row.name
  form.gender = row.gender
  form.ethnicity = row.ethnicity || '汉族'
  form.major = row.major || ''
  form.className = row.className || ''
  form.phone = row.phone || ''
  dialogVisible.value = true
}

async function submitForm() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const payload = {
      studentNo: form.studentNo,
      name: form.name,
      gender: form.gender,
      ethnicity: form.ethnicity,
      major: form.major,
      className: form.className,
      phone: form.phone
    }
    if (form.id) {
      await updateStudent(form.id, payload)
      ElMessage.success('修改成功')
    } else {
      await createStudent(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    await load()
  } catch (e) {
    // 错误提示由拦截器处理
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除学生「${row.name}（${row.studentNo}）」吗？删除后不可恢复。`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  try {
    await deleteStudent(row.id)
    ElMessage.success('删除成功，床位已自动释放')
    await load()
  } catch (e) {
    /* ignore */
  }
}

async function loadAvailableRooms(gender) {
  const data = await getAvailableRooms({ gender })
  availableRooms.value = data || []
}

async function openAllocate(row) {
  currentStudent.value = row
  allocateMode.value = 'allocate'
  allocateForm.roomId = null
  allocateForm.bedNo = null
  allocateForm.remark = ''
  await loadAvailableRooms(row.gender)
  allocateVisible.value = true
}

async function openAdjust(row) {
  currentStudent.value = row
  allocateMode.value = 'adjust'
  allocateForm.roomId = null
  allocateForm.bedNo = null
  allocateForm.remark = ''
  await loadAvailableRooms(row.gender)
  allocateVisible.value = true
}

async function submitAllocate() {
  if (!allocateForm.roomId) {
    ElMessage.warning('请选择目标寝室')
    return
  }
  submitting.value = true
  try {
    const payload = {
      studentId: currentStudent.value.id,
      roomId: allocateForm.roomId,
      bedNo: allocateForm.bedNo,
      remark: allocateForm.remark
    }
    if (allocateMode.value === 'allocate') {
      await manualAllocate(payload)
      ElMessage.success('分配成功')
    } else {
      await adjustAllocation(payload)
      ElMessage.success('调宿成功')
    }
    allocateVisible.value = false
    await load()
  } catch (e) {
    /* ignore */
  } finally {
    submitting.value = false
  }
}

async function handleCheckout(row) {
  try {
    await ElMessageBox.confirm(
      `确定为「${row.name}」办理退宿吗？退宿后将释放 ${row.apartmentNo}-${row.roomNo} 的 ${row.bedNo} 号床位。`,
      '退宿确认',
      { type: 'warning', confirmButtonText: '确定退宿', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  try {
    await checkoutAllocation({ studentId: row.id, remark: '办理退宿' })
    ElMessage.success('退宿成功，床位已释放')
    await load()
  } catch (e) {
    /* ignore */
  }
}

async function openHistory(row) {
  currentStudent.value = row
  history.value = []
  historyVisible.value = true
  try {
    const data = await getStudentAllocations(row.id)
    history.value = data || []
  } catch (e) {
    /* ignore */
  }
}

onMounted(async () => {
  await load()
  try {
    apartmentOptions.value = (await getApartmentOptions()) || []
  } catch (e) {
    /* ignore */
  }
})
</script>
