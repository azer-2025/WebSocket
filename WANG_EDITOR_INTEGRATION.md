# wangEditor 集成指南

本指南将详细介绍如何在 WebSocket 聊天室项目中集成 wangEditor，以支持发送表情、图片、视频、文件等富文本内容。

## 1. 安装依赖

首先需要安装 wangEditor 相关依赖包：

```bash
# 进入前端项目目录
cd websocketdemo

# 安装 wangEditor 核心包和 Vue 3 组件
npm install @wangeditor/editor @wangeditor/editor-for-vue@next
```

## 2. 引入 wangEditor

在 App.vue 中引入 wangEditor：

```javascript
// 在 <script setup> 部分添加以下代码
import { onMounted, onBeforeUnmount, shallowRef } from 'vue'
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import '@wangeditor/editor/dist/css/style.css'
```

## 3. 创建编辑器实例

在组件中创建编辑器实例：

```javascript
// 在响应式数据部分添加
const editorRef = shallowRef()
const toolbarRef = shallowRef()
const editorConfig = ref({})

// 在 onMounted 钩子中初始化编辑器配置
onMounted(() => {
  // 编辑器配置
  editorConfig.value = {
    placeholder: '请输入内容...',
    MENU_CONF: {
      // 上传图片配置
      uploadImage: {
        server: '/api/upload/image', // 图片上传地址
        fieldName: 'file',
        maxFileSize: 2 * 1024 * 1024, // 2M
        onBeforeUpload(file) {
          console.log('上传图片前', file)
          return file // 返回 false 可阻止上传
        },
        onProgress(progress) {
          console.log('上传进度', progress)
        },
        onSuccess(file, res) {
          console.log('上传成功', file, res)
        },
        onFailed(file, res) {
          console.log('上传失败', file, res)
          ElMessage.error('图片上传失败')
        },
        onError(file, err, res) {
          console.log('上传错误', file, err, res)
          ElMessage.error('图片上传错误')
        }
      },
      // 上传视频配置
      uploadVideo: {
        server: '/api/upload/video', // 视频上传地址
        fieldName: 'file',
        maxFileSize: 10 * 1024 * 1024, // 10M
        onBeforeUpload(file) {
          console.log('上传视频前', file)
          return file
        },
        onProgress(progress) {
          console.log('上传进度', progress)
        },
        onSuccess(file, res) {
          console.log('上传成功', file, res)
        },
        onFailed(file, res) {
          console.log('上传失败', file, res)
          ElMessage.error('视频上传失败')
        },
        onError(file, err, res) {
          console.log('上传错误', file, err, res)
          ElMessage.error('视频上传错误')
        }
      }
    }
  }
})

// 编辑器回调函数
const handleCreated = (editor) => {
  editorRef.value = editor // 记录 editor 实例
}
```

## 4. 更新模板

在模板中添加编辑器组件：

```vue
<template>
  <div class="input-section">
    <!-- wangEditor 工具栏 -->
    <div class="editor-toolbar" v-if="editorLoaded">
      <Toolbar
        :editor="editorRef"
        :defaultConfig="toolbarConfig"
        :mode="mode"
        style="border-bottom: 1px solid #ccc"
      />
    </div>
    
    <!-- wangEditor 编辑器 -->
    <div class="editor-container" v-if="editorLoaded">
      <Editor
        :defaultConfig="editorConfig"
        :mode="mode"
        :style="{ height: '150px', overflowY: 'hidden' }"
        @onCreated="handleCreated"
      />
    </div>
    
    <div class="editor-actions">
      <el-button 
        @click="sendMessage" 
        :disabled="!connected || !hasContent()"
        type="primary"
        size="large"
        class="send-btn"
      >
        <i class="el-icon-promotion"></i> 发送
      </el-button>
      <el-button 
        @click="leaveChat" 
        type="danger" 
        size="large"
        class="leave-btn"
      >
        <i class="el-icon-switch-button"></i> 离开
      </el-button>
    </div>
  </div>
</template>
```

## 5. 更新发送消息逻辑

修改发送消息的函数以支持富文本内容：

```javascript
// 发送消息
const sendMessage = () => {
  if (!editorRef.value || !hasContent()) {
    ElMessage.warning('请输入消息内容')
    return
  }

  const content = editorRef.value.getHtml()
  if (!content || content === '<p><br></p>') {
    ElMessage.warning('请输入消息内容')
    return
  }

  const chatMessage = {
    sender: username.value,
    content: content,
    type: 'CHAT'
  }

  stompClient.publish({
    destination: '/app/chat.send',
    body: JSON.stringify(chatMessage)
  })

  // 清空编辑器内容
  editorRef.value.clear()
}
```

## 6. 添加工具栏配置

```javascript
// 在响应式数据部分添加
const toolbarConfig = ref({})
const mode = ref('default') // 或 'simple'

onMounted(() => {
  // 工具栏配置
  toolbarConfig.value = {
    excludeKeys: [
      'group-video', // 如果不需要视频分组
      'fullScreen'   // 如果不需要全屏
    ]
  }
})
```

## 7. 组件销毁时清理资源

```javascript
// 在 onBeforeUnmount 钩子中销毁编辑器
onBeforeUnmount(() => {
  const editor = editorRef.value
  if (editor == null) return
  editor.destroy() // 组件销毁时销毁编辑器
})
```

## 8. 后端文件上传接口

为了支持图片、视频等文件上传，需要在后端实现相应的上传接口。以下是一个简单的 Spring Boot 示例：

```java
@RestController
@RequestMapping("/api/upload")
public class FileUploadController {
    
    @PostMapping("/image")
    public ResponseEntity<?> uploadImage(@RequestParam("file") MultipartFile file) {
        // 处理图片上传逻辑
        // 保存文件并返回访问URL
        String url = saveFile(file);
        Map<String, Object> result = new HashMap<>();
        result.put("errno", 0);
        result.put("data", Collections.singletonList(Map.of("url", url)));
        return ResponseEntity.ok(result);
    }
    
    @PostMapping("/video")
    public ResponseEntity<?> uploadVideo(@RequestParam("file") MultipartFile file) {
        // 处理视频上传逻辑
        // 保存文件并返回访问URL
        String url = saveFile(file);
        Map<String, Object> result = new HashMap<>();
        result.put("errno", 0);
        result.put("data", Collections.singletonList(Map.of("url", url)));
        return ResponseEntity.ok(result);
    }
    
    private String saveFile(MultipartFile file) {
        // 实现文件保存逻辑
        // 返回文件访问URL
        return "http://localhost:8080/uploads/" + file.getOriginalFilename();
    }
}
```

## 9. 样式优化

添加以下样式以优化编辑器显示效果：

```css
.editor-toolbar {
  border: 1px solid #dcdfe6;
  border-bottom: none;
  border-radius: 8px 8px 0 0;
  background-color: #fff;
}

.editor-container {
  border: 1px solid #dcdfe6;
  border-radius: 0 0 8px 8px;
  overflow: hidden;
}

.editor-container :deep(.w-e-text-container) {
  height: 150px !important;
}

.editor-container :deep(.w-e-toolbar) {
  flex-wrap: wrap;
}
```

## 10. 安全注意事项

1. **文件类型验证**：在后端验证上传文件的类型和大小
2. **文件存储**：将上传的文件存储在安全的位置
3. **访问控制**：确保只有授权用户可以上传和访问文件
4. **内容过滤**：对用户输入的内容进行适当的过滤和转义

## 11. 功能特点

集成 wangEditor 后，聊天室将支持以下功能：

- **文本格式化**：粗体、斜体、下划线、删除线等
- **列表**：有序列表、无序列表
- **对齐方式**：左对齐、居中、右对齐
- **链接**：插入超链接
- **表情**：插入表情符号
- **图片**：上传和插入图片
- **视频**：上传和插入视频
- **音频**：上传和插入音频
- **代码块**：插入代码片段
- **引用**：插入引用块
- **表格**：插入表格

通过以上步骤，您就可以在聊天室中使用功能丰富的富文本编辑器，大大提升用户体验。