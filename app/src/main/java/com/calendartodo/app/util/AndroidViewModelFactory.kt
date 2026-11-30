package com.calendartodo.app.util

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

/**
 * 通用 AndroidViewModel 工厂。
 * 用法：ViewModelProvider.AndroidViewModelFactory.getInstance(application)
 * 或直接在 viewModel() 中传 factory。
 *
 * 避免使用 viewModelFactory{ initializer{} } 引发的 APPLICATION_KEY / SavedStateHandle
 * 在不同 lifecycle 版本下路径不一致的问题。
 */
class AndroidViewModelFactory<T : AndroidViewModel>(
    private val application: Application,
    private val creator: (Application) -> T
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <V : ViewModel> create(modelClass: Class<V>): V {
        return creator(application) as V
    }
}

/**
 * 带 SavedStateHandle 的工厂。
 */
class SavedStateViewModelFactory<T : AndroidViewModel>(
    private val application: Application,
    private val creator: (Application, androidx.lifecycle.SavedStateHandle) -> T
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <V : ViewModel> create(modelClass: Class<V>): V {
        val handle = androidx.lifecycle.SavedStateHandle()
        return creator(application, handle) as V
    }
}
