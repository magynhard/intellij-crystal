atomic.value = ex = ExceptionHandler.new(arg)
a.b = c.d = 1
a.b = arr[0] = 1
a.b = arr[0] = ex = 1
a.b ||= c = 1
a.b = c = 1 if cond
foo().bar[0] = ex = 1
a.b =
  ex = 1
