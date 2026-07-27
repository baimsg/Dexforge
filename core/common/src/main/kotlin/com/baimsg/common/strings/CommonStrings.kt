package com.baimsg.common.strings

/**
 * Create by Baimsg on 2024/2/21
 *
 **/
public sealed class CommonStrings : Strings<CommonStrings>(Bindings) {
    public data object Unknown : CommonStrings()
    public data object Retry : CommonStrings()
    public data object Refresh : CommonStrings()
    public data object Back : CommonStrings()
    public data object More : CommonStrings()
    public data object Cancel : CommonStrings()
    public data object UserAgreement : CommonStrings()
    public data object Disagreed : CommonStrings()
    public data object Agreed : CommonStrings()
    public data object NotPromptAgain : CommonStrings()
    public data object GoAndSee : CommonStrings()
    public data object Sure : CommonStrings()
    public data object Search : CommonStrings()
    public data object LoadFail : CommonStrings()
    public data object Loading : CommonStrings()
    public data object NoMore : CommonStrings()
    public data object EmptyData : CommonStrings()
    public data object Download : CommonStrings()
    public data object Downloaded : CommonStrings()
    public data object Collect : CommonStrings()
    public data object Collected : CommonStrings()
    public data object Share : CommonStrings()
    public data object Delete : CommonStrings()
    public data object Filter : CommonStrings()
    public data object Filters : CommonStrings()
    public data object Sorting : CommonStrings()
    public data object Settings : CommonStrings()
    public data object LightMode : CommonStrings()
    public data object DarkMode : CommonStrings()
    public data object AutoMode : CommonStrings()
    public data object Activated : CommonStrings()
    public data object Inactivated : CommonStrings()
    public data object Key : CommonStrings()
    public data object Iv : CommonStrings()
    public data object AAD : CommonStrings()
    public data object Tag : CommonStrings()
    public data object Message : CommonStrings()
    public data object Edit : CommonStrings()
    public data object CopyAll : CommonStrings()
    public data object FreeCopy : CommonStrings()
    public data object TextDecryption : CommonStrings()
    public data object PreviewHex : CommonStrings()
    public data object PreviewBase64 : CommonStrings()
    public data object PreviewRaw : CommonStrings()
    public data object PreviewPicture : CommonStrings()
    public data object Save : CommonStrings()

    private object Bindings : StringsBindings<CommonStrings>(
        Lang.SIMPLIFIED_CHINESE to { item, _ ->
            when (item) {
                Unknown -> "未知"
                Retry -> "重试"
                Refresh -> "刷新"
                Back -> "返回"
                More -> "更多"
                Cancel -> "取消"
                UserAgreement -> "用户协议"
                Disagreed -> "不同意"
                Agreed -> "同意"
                NotPromptAgain -> "不再提示"
                GoAndSee -> "去看看"
                Sure -> "确定"
                Search -> "搜索"
                Loading -> "努力加载中"
                LoadFail -> "加载失败:("
                NoMore -> "到底啦"
                EmptyData -> "没有数据:("
                Download -> "下载"
                Downloaded -> "已下载"
                Collect -> "收藏"
                Collected -> "已收藏"
                Share -> "分享"
                Delete -> "删除"
                Filter -> "过滤"
                Filters -> "筛选器"
                Sorting -> "排序"
                Settings -> "设置"
                LightMode -> "日间模式"
                DarkMode -> "夜间模式"
                AutoMode -> "自动模式"
                Activated -> "已激活"
                Inactivated -> "未激活"
                Key -> "密钥"
                Iv -> "偏移量"
                AAD -> "关联数据"
                Tag -> "标签"
                Message -> "报文"
                Edit -> "编辑"
                CopyAll -> "全部复制"
                FreeCopy -> "自由复制"
                TextDecryption -> "文本解密"
                PreviewHex -> "预览 Hex"
                PreviewBase64 -> "预览 Base64"
                PreviewRaw -> "预览 Raw"
                PreviewPicture -> "预览图片"
                Save -> "保存"
            }
        },
        Lang.TRADITIONAL_CHINESE to { item, _ ->
            when (item) {
                Unknown -> "未知"
                Retry -> "重試"
                Refresh -> "刷新"
                Back -> "返回"
                More -> "更多"
                Cancel -> "取消"
                UserAgreement -> "用戶協議"
                Disagreed -> "不同意"
                Agreed -> "同意"
                NotPromptAgain -> "不再提示"
                GoAndSee -> "去看看"
                Sure -> "確定"
                Search -> "搜索"
                Loading -> "努力加載中"
                LoadFail -> "加載失敗:("
                NoMore -> "到底啦"
                EmptyData -> "沒有數據:("
                Download -> "下載"
                Downloaded -> "已下載"
                Collect -> "收藏"
                Collected -> "已收藏"
                Share -> "分享"
                Delete -> "刪除"
                Filter -> "過濾"
                Filters -> "過濾器"
                Sorting -> "排序"
                Settings -> "設置"
                LightMode -> "日間模式"
                DarkMode -> "夜間模式"
                AutoMode -> "自動模式"
                Activated -> "已激活"
                Inactivated -> "未激活"
                Key -> "密鑰"
                Iv -> "偏移量"
                AAD -> "關聯數據"
                Tag -> "標籤"
                Message -> "報文"
                Edit -> "編輯"
                CopyAll -> "全部複製"
                FreeCopy -> "自由複製"
                TextDecryption -> "文本解密"
                PreviewHex -> "預覽 Hex"
                PreviewBase64 -> "預覽 Base64"
                PreviewRaw -> "預覽 Raw"
                PreviewPicture -> "預覽圖片"
                Save -> "保存"
            }
        },
        Lang.ENGLISH to { item, _ ->
            when (item) {
                Unknown -> "Unknown"
                Retry -> "Retry"
                Refresh -> "Refresh"
                Back -> "back"
                More -> "More"
                Cancel -> "Cancel"
                UserAgreement -> "User agreement"
                Disagreed -> "Disagreed"
                Agreed -> "Agreed"
                NotPromptAgain -> "Dismiss"
                GoAndSee -> "Go and see"
                Sure -> "Sure"
                Search -> "Search"
                Loading -> "Loading..."
                LoadFail -> "Load failed :("
                NoMore -> "No more"
                EmptyData -> "Empty data :("
                Download -> "Download"
                Downloaded -> "Downloaded"
                Collect -> "Collect"
                Collected -> "Collected"
                Share -> "Share"
                Delete -> "Delete"
                Filter -> "Filter"
                Filters -> "Filters"
                Sorting -> "Sorting"
                Settings -> "Settings"
                LightMode -> "Light"
                DarkMode -> "Dark"
                AutoMode -> "AutoMode"
                Activated -> "Activated"
                Inactivated -> "Inactivated"
                Key -> "Key"
                Iv -> "Iv"
                AAD -> "AAD"
                Tag -> "Tag"
                Message -> "Message"
                Edit -> "Edit"
                CopyAll -> "Copy all"
                FreeCopy -> "Free copy"
                TextDecryption -> "Text decryption"
                PreviewHex -> "Preview hex"
                PreviewBase64 -> "Preview base64"
                PreviewRaw -> "Preview raw"
                PreviewPicture -> "Preview picture"
                Save -> "Save"
            }
        })
}