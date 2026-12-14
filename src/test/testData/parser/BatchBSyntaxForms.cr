def heredocs_in_collections
  files = {
    "src/app.cr" => <<-CRYSTAL,
      puts "app"
    CRYSTAL
    "src/routes.cr" => <<-CRYSTAL,
      puts "routes"
    CRYSTAL
  }
  urls = collect([
    {"Router.swift", "a" + <<-SWIFT},
      class Router {}
      SWIFT
    {"App.swift", <<-SWIFT},
      class App {}
      SWIFT
  ])
  parse(<<-'PHP').should eq([
    ['a' => 1]
    PHP
    "GET /a",
  ])
  {files, urls}
end

def control_flow_and_assignments(node, registered, path, name, flag)
  node = fetch(node) || return if flag
  items = [1, 2]
  items.each do |x|
    y = fetch(x) || next if flag
    yield (flag ? y : nil), x
  end
  list = (registered[path] ||= Hash(String, Array(String)).new)[name] ||= [] of String
  heads, by_name = @binding_index ||= begin
    {list, name}
  end
  {heads, by_name}
end

def percent_and_interpolation(io, items, i)
  # Comment ending with a period.
  json = %({"files": []})
  raw = "base: \"#{String.new(Bytes[0xff, 0xfe, 0b1010, 0o77])}\"\n"
  io << %(  if (method === "#{%w[GET POST PUT DELETE][i % 4]}") { q#{i} }\n)
  methods = items.map(&.["request"].["method"].as_s)
  {json, raw, methods}
end

def proc_rescue_and_bare_namespace
  outcome = ->(block : -> String) do
    block.call
  rescue e
    e.class.name
  end
  path "/absolute/reports", ::Admin::ReportsHandler, name: "absolute_reports"
  outcome
end
