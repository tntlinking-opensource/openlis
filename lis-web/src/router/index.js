import { createRouter, createWebHistory } from 'vue-router'
import Login from '../views/Login.vue'
import MainFrame from '../views/MainFrame.vue'
import SampleManagement from '../views/SampleManagement.vue'
import SampleAccept from '../views/SampleAccept.vue'
import InpatientSampling from '../views/InpatientSampling.vue'
import OutpatientSampling from '../views/OutpatientSampling.vue'
import PatientApplication from '../views/PatientApplication.vue'
import QcManagement from '../views/QcManagement.vue'
import QueryStatistics from '../views/QueryStatistics.vue'
import CollectDataQuery from '../views/CollectDataQuery.vue'
import ReportReview from '../views/ReportReview.vue'
import ChannelValueSetting from '../views/ChannelValueSetting.vue'
import DoctorReportQuery from '../views/DoctorReportQuery.vue'
import PublicDoctorReportQuery from '../views/PublicDoctorReportQuery.vue'
import InterfaceManagement from '../views/InterfaceManagement.vue'
import UserDepartmentSettings from '../views/UserDepartmentSettings.vue'

const routes = [
  {
    path: '/',
    redirect: '/login'
  },
  {
    path: '/login',
    name: 'Login',
    component: Login
  },
  {
    path: '/doctor-report-query',
    name: 'PublicDoctorReportQuery',
    component: PublicDoctorReportQuery
  },
  {
    path: '/main',
    name: 'MainFrame',
    component: MainFrame,
    children: [
      {
        path: 'sample',
        name: 'SampleManagement',
        component: SampleManagement
      },
      {
        path: 'sample-accept',
        name: 'SampleAccept',
        component: SampleAccept
      },
      {
        path: 'inpatient-sampling',
        name: 'InpatientSampling',
        component: InpatientSampling
      },
      {
        path: 'outpatient-sampling',
        name: 'OutpatientSampling',
        component: OutpatientSampling
      },
      {
        path: 'patient-application',
        name: 'PatientApplication',
        component: PatientApplication,
        beforeEnter: async () => {
          try {
            const user = JSON.parse(localStorage.getItem('user') || '{}')
            if (!user.czydm) return '/login'
            const response = await fetch(
              `/api/system/permission/my-menus?czydm=${encodeURIComponent(user.czydm)}`
            )
            const permissions = await response.json()
            return Array.isArray(permissions) && permissions.includes('patient_application')
              ? true
              : '/main'
          } catch (error) {
            return '/main'
          }
        }
      },
      {
        path: 'report-review',
        name: 'ReportReview',
        component: ReportReview
      },
      {
        path: 'qc',
        name: 'QcManagement',
        component: QcManagement
      },
      {
        path: 'query',
        name: 'QueryStatistics',
        component: QueryStatistics
      },
      {
        path: 'query-collect',
        name: 'CollectDataQuery',
        component: CollectDataQuery
      },
      {
        path: 'channel-value-setting',
        name: 'ChannelValueSetting',
        component: ChannelValueSetting
      },
      {
        path: 'doctor-report-query',
        name: 'DoctorReportQuery',
        component: DoctorReportQuery,
        beforeEnter: (to) => {
          if (!localStorage.getItem('user')) {
            return { path: '/doctor-report-query', query: to.query }
          }
          return true
        }
      },
      {
        path: 'interface-management',
        name: 'InterfaceManagement',
        component: InterfaceManagement
      },
      {
        path: 'user-department-settings',
        name: 'UserDepartmentSettings',
        component: UserDepartmentSettings
      },
      {
        path: 'jasper-report',
        redirect: '/main/web-report-designer'
      },
      {
        path: 'web-report-designer',
        name: 'FreeReportDesigner',
        component: () => import('../views/FreeReportDesigner.vue')
      }
    ]
  },
  // 兼容旧路由：/sample 重定向到 /main/sample
  {
    path: '/sample',
    redirect: '/main/sample'
  },
  {
    path: '/qc',
    redirect: '/main/qc'
  },
  {
    path: '/query',
    redirect: '/main/query'
  },
  // 注意：6.1-6.5等功能现在通过对话框实现，不再使用独立路由
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router
