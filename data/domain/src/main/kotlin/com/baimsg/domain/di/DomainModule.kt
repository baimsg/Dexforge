@file:Suppress("unused")

package com.baimsg.domain.di

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/**
 * Create by Baimsg on 2026/3/17
 *
 */
@Module
@Configuration("data")
@ComponentScan("com.baimsg.domain")
internal object DomainModule