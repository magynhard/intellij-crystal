private CLOSE_HOOK = ->(io : IO) : Nil { io.close }

def procs_and_interpolations(counter : Int32, cond : Bool, str : String)
  keepalive = ->(_id : Int64) : Int32 do
    1
  end
  fn = ->::Log::Severity.parse(String)
  label = "param#{counter += 1}"
  re = cond ? /foo/ : /bar/
  cleaned = str.gsub(%r{/\*.*?\*/}m, " ")
  verbatim = true
  {keepalive, fn, label, re, cleaned, verbatim}
end

def indexed_assignments(memo, cache, key)
  a, b = cache[key] ||= {1, 2}
  return memo[key] = [a, b] if cache[key] ||= nil
  a
end
