#!/usr/bin/env ruby
# frozen_string_literal: true

# Mirrors the on-disk feature folders of app-ios/Bookclub and app-ios/BookclubTests into
# Bookclub.xcodeproj: one PBXGroup per folder, one file reference per .swift file, and a Sources
# build-phase entry for each. Run it after adding, moving, splitting, or deleting Swift files.
#
#   GEM_HOME=... ruby scripts/architecture/sync_xcodeproj.rb
#
# Requires the `xcodeproj` gem (bundled with CocoaPods: `pod` at /opt/homebrew/bin/pod).
# Non-Swift entries (entitlements, Resources/, Config/) are left untouched.

pods_gems = Dir.glob('/opt/homebrew/Cellar/cocoapods/*/libexec/gems/*/lib').sort
pods_gems.each { |dir| $LOAD_PATH.unshift(dir) unless $LOAD_PATH.include?(dir) }
require 'xcodeproj'

ROOT = File.expand_path('../..', __dir__)
PROJECT_PATH = ENV.fetch('XCODEPROJ', File.join(ROOT, 'app-ios', 'Bookclub.xcodeproj'))

TARGETS = {
  'Bookclub' => 'Bookclub',
  'BookclubTests' => 'BookclubTests'
}.freeze

project = Xcodeproj::Project.open(PROJECT_PATH)

def swift_files(dir)
  Dir.glob(File.join(dir, '**', '*.swift')).sort
end

def ensure_group(parent, name)
  parent.children.find { |c| c.isa == 'PBXGroup' && (c.path == name || c.name == name) } ||
    parent.new_group(name, name)
end

TARGETS.each do |target_name, folder|
  target = project.targets.find { |t| t.name == target_name } or abort("target #{target_name} missing")
  base_dir = File.join(ROOT, 'app-ios', folder)
  root_group = project.main_group.children.find { |c| c.isa == 'PBXGroup' && (c.path == folder || c.name == folder) } or
    abort("group #{folder} missing")
  sources = target.source_build_phase

  disk = swift_files(base_dir).map { |p| p.sub("#{base_dir}/", '') }

  # Drop every existing Swift file reference under the root group; they are re-created from disk.
  existing = {}
  collect = lambda do |group, prefix|
    group.children.dup.each do |child|
      if child.isa == 'PBXGroup'
        next if child.path == 'Resources' && prefix.empty?
        collect.call(child, File.join(prefix, child.path.to_s))
      elsif child.isa == 'PBXFileReference' && child.path.to_s.end_with?('.swift')
        existing[File.join(prefix, child.path.to_s).sub(%r{\A/}, '')] = child
      end
    end
  end
  collect.call(root_group, '')

  # Remove references (and build files) for files that moved or vanished.
  (existing.keys - disk).each do |relative|
    ref = existing[relative]
    sources.files.dup.each { |bf| bf.remove_from_project if bf.file_ref == ref }
    ref.remove_from_project
  end

  # Add references for new paths, creating folder groups on demand; keep untouched refs in place.
  (disk - existing.keys).each do |relative|
    parts = relative.split('/')
    group = root_group
    parts[0...-1].each { |part| group = ensure_group(group, part) }
    ref = group.new_file(parts.last)
    sources.add_file_reference(ref, true)
  end

  # Existing refs that stayed at the root group must also live in their folder group if disk changed
  # depth; handled by the remove/add pair above. Prune empty groups left behind.
  prune = lambda do |group|
    group.children.dup.each do |child|
      next unless child.isa == 'PBXGroup'
      prune.call(child)
      child.remove_from_project if child.children.empty? && child.path != 'Resources'
    end
  end
  prune.call(root_group)

  # Keep groups sorted: folders first, then files, alphabetically (stable diffs).
  sort = lambda do |group|
    group.children.each { |child| sort.call(child) if child.isa == 'PBXGroup' }
    group.sort_by_type! if group.respond_to?(:sort_by_type!)
  end
  sort.call(root_group)
end

project.save
puts "synced #{PROJECT_PATH}"
