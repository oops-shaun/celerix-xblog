import request from '../request'
import type { ResponseResult } from '@/types/entity'

// ================= 类型契约 =================
export interface Menu {
    id: number
    menuName: string
    parentId: number
    orderNum: number
    path?: string
    component?: string
    isFrame: number
    menuType: 'M' | 'C' | 'F' // M目录, C菜单, F按钮
    visible: string
    status: string
    perms?: string
    icon?: string
    createTime?: string
    children?: Menu[]
}

export interface MenuQuery {
    menuName?: string
    status?: string
}

export interface MenuForm extends Omit<Menu, 'id' | 'children' | 'createTime'> {
    id?: number
}

// ================= API 定义 =================
/**
 * @description 获取菜单列表 (后台已说明支持树形/扁平结构)
 */
export const listMenuApi = (params?: MenuQuery) => {
    return request.get<any, ResponseResult<Menu[]>>('/system/menu/list', { params })
}

/**
 * @description 获取菜单树结构下拉 (用于表单选择上级)
 */
export const treeSelectMenuApi = () => {
    // 假设后端返回的数据结构中包含 id, menuName, children
    return request.get<any, ResponseResult<any[]>>('/system/menu/treeSelect')
}

/**
 * @description 根据ID获取菜单详情
 */
export const getMenuApi = (menuId: number) => {
    return request.get<any, ResponseResult<Menu>>(`/system/menu/${menuId}`)
}

/**
 * @description 新增菜单
 */
export const addMenuApi = (data: MenuForm) => {
    return request.post<any, ResponseResult<void>>('/system/menu', data)
}

/**
 * @description 修改菜单
 */
export const updateMenuApi = (data: MenuForm) => {
    return request.put<any, ResponseResult<void>>('/system/menu', data)
}

/**
 * @description 删除菜单
 */
export const deleteMenuApi = (menuId: number) => {
    return request.delete<any, ResponseResult<void>>(`/system/menu/${menuId}`)
}