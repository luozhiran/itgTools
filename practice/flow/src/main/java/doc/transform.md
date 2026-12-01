# ✅ transform 一句话

`transform` 是 Flow **最通用的转换算子**，给你一个 `FlowCollector<R>`，你可以**随意 emit 多次、选择性不 emit、中间穿插 suspend 逻辑**，`map/filter` 底层都可以用它实现Kotlin