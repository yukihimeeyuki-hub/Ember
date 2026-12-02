<script lang="ts" setup>
import Underline from "@tiptap/extension-underline"
import StarterKit from "@tiptap/starter-kit"
import { EditorContent, useEditor } from "@tiptap/vue-3"

const props = defineProps<{ modelValue: string }>()
const emit = defineEmits<{ "update:modelValue": [value: string] }>()

const editor = useEditor({
  content: props.modelValue || "",
  extensions: [StarterKit, Underline],
  onUpdate: ({ editor: currentEditor }) => emit("update:modelValue", currentEditor.getHTML())
})

watch(() => props.modelValue, (value) => {
  const instance = editor.value
  if (instance && instance.getHTML() !== (value || "")) {
    instance.commands.setContent(value || "", { emitUpdate: false })
  }
})
</script>

<template>
  <div class="rich-text-editor">
    <div v-if="editor" class="toolbar">
      <el-button size="small" :type="editor.isActive('bold') ? 'primary' : 'default'" @click="editor.chain().focus().toggleBold().run()">
        粗体
      </el-button>
      <el-button size="small" :type="editor.isActive('italic') ? 'primary' : 'default'" @click="editor.chain().focus().toggleItalic().run()">
        斜体
      </el-button>
      <el-button size="small" :type="editor.isActive('underline') ? 'primary' : 'default'" @click="editor.chain().focus().toggleUnderline().run()">
        下划线
      </el-button>
      <el-button size="small" :type="editor.isActive('bulletList') ? 'primary' : 'default'" @click="editor.chain().focus().toggleBulletList().run()">
        项目列表
      </el-button>
      <el-button size="small" :type="editor.isActive('orderedList') ? 'primary' : 'default'" @click="editor.chain().focus().toggleOrderedList().run()">
        编号列表
      </el-button>
      <el-button size="small" @click="editor.chain().focus().undo().run()">
        撤销
      </el-button>
      <el-button size="small" @click="editor.chain().focus().redo().run()">
        重做
      </el-button>
    </div>
    <EditorContent :editor="editor" class="editor-content" />
  </div>
</template>

<style lang="scss" scoped>
.rich-text-editor {
  width: 100%;
  overflow: hidden;
  border: 1px solid var(--el-border-color);
  border-radius: var(--el-border-radius-base);
  &:focus-within {
    border-color: var(--el-color-primary);
  }
  .toolbar {
    display: flex;
    flex-wrap: wrap;
    gap: 4px;
    padding: 8px;
    border-bottom: 1px solid var(--el-border-color-lighter);
  }
  .editor-content {
    min-height: 160px;
    padding: 8px 12px;
    :deep(.tiptap) {
      min-height: 140px;
      outline: none;
    }
    :deep(.tiptap p) {
      margin: 0 0 8px;
    }
    :deep(.tiptap ul),
    :deep(.tiptap ol) {
      padding-left: 24px;
    }
  }
}
</style>
