package kz.sukaloriya.core

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kz.sukaloriya.SuKaloriyaApp
import kz.sukaloriya.diary.DiaryViewModel
import kz.sukaloriya.home.HomeViewModel
import kz.sukaloriya.profile.ProfileViewModel
import kz.sukaloriya.report.ReportViewModel
import kz.sukaloriya.search.SearchViewModel
import kz.sukaloriya.water.WaterViewModel

private val CreationExtras.container: AppContainer
    get() = (this[APPLICATION_KEY] as SuKaloriyaApp).container

val AppViewModelFactory = viewModelFactory {
    initializer { SearchViewModel(container.productRepository, container.diaryRepository) }
    initializer { DiaryViewModel(container.diaryRepository) }
    initializer { WaterViewModel(container.waterRepository, container.settings, container.reminderScheduler) }
    initializer { HomeViewModel(container.diaryRepository, container.waterRepository, container.settings) }
    initializer { ReportViewModel(container.diaryRepository, container.waterRepository, container.settings) }
    initializer {
        ProfileViewModel(
            container.settings,
            container.weightRepository,
            container.diaryRepository,
            container.waterRepository,
        )
    }
}
