package com.jdcr.jdcrmultistate

/** 当前区域唯一可见的状态。每一项都可以从任意状态直接进入。 */
enum class MultiState {
    Loading,
    Content,
    Empty,
    Error,
    Offline,
    Extra,
    Custom,
}
