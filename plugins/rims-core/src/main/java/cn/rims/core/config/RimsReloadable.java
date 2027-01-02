package cn.rims.core.config;

/**
 * 统一热重载接口：各 RIMS 插件注册到 ReloadRegistry 后，
 * 在 /rgui 修改配置或执行 /rims reload 时会立刻回调此方法刷新内存缓存。
 */
@FunctionalInterface
public interface RimsReloadable {
    void onRimsReload();
}
